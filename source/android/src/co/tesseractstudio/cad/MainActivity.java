package co.tesseractstudio.cad;

import android.app.Activity;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Tesseract CAD for Android.
 *
 * The app itself is the same web app as the website, bundled inside the APK under assets/www and served to a
 * WebView from https://appassets.androidplatform.net/ (a private address that never touches the network).
 * Nothing goes online. (The sideload build, not the Google Play build, can also check for and install its own updates:
 * see Flavor, Updater and UpdateBridge.)
 *
 * This class adds what a browser normally provides: picking files, "Open with" and "Share to" from other apps,
 * saving and sharing exported files and the back button.
 * The page talks to it through window.TCNative (see Bridge) and gets answers through window.tcNativeCb(id, state, msg).
 */
public class MainActivity extends Activity {
    static final String TAG = "TesseractCAD";
    static final String HOST = "appassets.androidplatform.net";
    static final String BASE = "https://" + HOST + "/";
    static final int REQ_OPEN = 11, REQ_SAVE = 12;

    WebView web;
    FrameLayout root;
    final Handler ui = new Handler(Looper.getMainLooper());
    ValueCallback<Uri[]> fileCb;
    final List<String[]> incoming = new ArrayList<>(); // {name, url} of files handed to the app, waiting for the page
    int sharedSeq = 0;
    String saveId; byte[] saveBytes;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Window w = getWindow();
        // Edge to edge (Android 15+ always does this); padding below keeps the page clear of the bars and the keyboard.
        if (Build.VERSION.SDK_INT >= 30) w.setDecorFitsSystemWindows(false);
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        root = new FrameLayout(this);
        root.setBackgroundColor(0xFF161618);
        web = new WebView(this);
        root.addView(web, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(i.left, i.top, i.right, i.bottom);
                return WindowInsets.CONSUMED;
            }
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(), insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });
        setContentView(root);
        applyBars("#161618", false);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setTextZoom(100);
        s.setMediaPlaybackRequiresUserGesture(true);
        if ((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) WebView.setWebContentsDebuggingEnabled(true);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
                return serve(req.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri u = req.getUrl();
                if (HOST.equals(u.getHost())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { Log.w(TAG, "no app for " + u); }
                return true; // e-mail and web links open in their own apps
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*"); // DWG files have no reliable type on Android, so show everything
                if (params.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE) i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                try { startActivityForResult(i, REQ_OPEN); } catch (Exception e) { fileCb = null; cb.onReceiveValue(null); return false; }
                return true;
            }

            @Override
            public boolean onConsoleMessage(ConsoleMessage m) {
                Log.i(TAG, "console: " + m.message() + " @" + m.sourceId() + ":" + m.lineNumber());
                return true;
            }
        });
        web.addJavascriptInterface(Flavor.bridge(this), "TCNative");

        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::onBack);
        }
        clearDir(new File(getCacheDir(), "shared"));
        clearDir(new File(getCacheDir(), "share"));
        handleIntent(getIntent());
        web.loadUrl(BASE + "index.html");
    }

    // ---------- serving the bundled app ----------
    static String mime(String p) {
        String n = p.toLowerCase();
        if (n.endsWith(".html")) return "text/html";
        if (n.endsWith(".js") || n.endsWith(".mjs")) return "text/javascript";
        if (n.endsWith(".css")) return "text/css";
        if (n.endsWith(".json")) return "application/json";
        if (n.endsWith(".wasm")) return "application/wasm";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".webp")) return "image/webp";
        if (n.endsWith(".ico")) return "image/x-icon";
        if (n.endsWith(".svg")) return "image/svg+xml";
        if (n.endsWith(".woff2")) return "font/woff2";
        if (n.endsWith(".webmanifest")) return "application/manifest+json";
        if (n.endsWith(".txt")) return "text/plain";
        return "application/octet-stream";
    }

    WebResourceResponse serve(Uri u) {
        if (!HOST.equals(u.getHost())) {
            // Anything that is not the app's own bundled files. The sideload build lets it go to the network (only its update
            // check does); the Play build has no network permission and answers with an empty 403 so nothing is even attempted.
            return Flavor.NETWORK ? null : new WebResourceResponse("text/plain", "utf-8", 403, "Forbidden", new HashMap<String, String>(), new ByteArrayInputStream(new byte[0]));
        }
        String path = u.getPath();
        if (path == null || path.isEmpty() || path.equals("/")) path = "/index.html";
        Map<String, String> h = new HashMap<>();
        h.put("Access-Control-Allow-Origin", "*");
        h.put("Cache-Control", "no-cache");
        try {
            InputStream in;
            String type;
            if (path.startsWith("/shared/")) {
                String n = path.substring(8).replaceAll("[^0-9]", "");
                in = new FileInputStream(new File(new File(getCacheDir(), "shared"), n));
                type = "application/octet-stream";
            } else {
                if (path.contains("..")) throw new IOException("bad path");
                in = getAssets().open("www" + path);
                type = mime(path);
            }
            String enc = type.startsWith("text/") || type.equals("application/json") ? "utf-8" : null;
            return new WebResourceResponse(type, enc, 200, "OK", h, in);
        } catch (IOException e) {
            return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", h, new ByteArrayInputStream(new byte[0]));
        }
    }

    // ---------- talking to the page ----------
    void cb(String id, String state, String msg) {
        if (id == null) return;
        final String js = "window.tcNativeCb&&tcNativeCb(" + JSONObject.quote(id) + "," + JSONObject.quote(state) + "," + JSONObject.quote(msg == null ? "" : msg) + ")";
        ui.post(() -> web.evaluateJavascript(js, null));
    }

    void applyBars(String color, boolean light) {
        try { root.setBackgroundColor(Color.parseColor(color)); } catch (Exception e) { return; }
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                int both = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                c.setSystemBarsAppearance(light ? both : 0, both);
            }
        } else {
            int f = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if (light) f |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            getWindow().getDecorView().setSystemUiVisibility(f);
        }
    }

    class Bridge {
        /** Files opened with or shared to the app since the page last asked: [{name, url}] */
        @JavascriptInterface
        public String pendingFiles() {
            JSONArray a = new JSONArray();
            synchronized (incoming) {
                for (String[] f : incoming) {
                    JSONObject o = new JSONObject();
                    try { o.put("name", f[0]); o.put("url", f[1]); } catch (Exception ignored) { }
                    a.put(o);
                }
                incoming.clear();
            }
            return a.toString();
        }

        /** Save a file with Android's own "save as" picker. */
        @JavascriptInterface
        public void saveFile(String id, String name, String type, String b64) {
            final byte[] bytes;
            try { bytes = Base64.decode(b64, Base64.DEFAULT); } catch (Exception e) { cb(id, "error", "the file could not be prepared"); return; }
            ui.post(() -> {
                saveId = id; saveBytes = bytes;
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType(type == null || type.isEmpty() ? "application/octet-stream" : type);
                i.putExtra(Intent.EXTRA_TITLE, name);
                try { startActivityForResult(i, REQ_SAVE); } catch (Exception e) { saveId = null; saveBytes = null; cb(id, "error", "no file picker on this phone"); }
            });
        }

        /** Share a file through Android's share sheet (any type: DWG and DXF go to WhatsApp as documents). */
        @JavascriptInterface
        public void shareFile(String id, String name, String type, String b64) {
            try {
                byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
                String safe = ShareProvider.safeName(name);
                File dir = new File(getCacheDir(), "share");
                dir.mkdirs();
                try (OutputStream o = new FileOutputStream(new File(dir, safe))) { o.write(bytes); }
                Uri u = Uri.parse("content://" + ShareProvider.AUTHORITY + "/" + Uri.encode(safe));
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType(type == null || type.isEmpty() ? "application/octet-stream" : type);
                i.putExtra(Intent.EXTRA_STREAM, u);
                i.setClipData(ClipData.newRawUri(safe, u));
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                Intent chooser = Intent.createChooser(i, "Share " + safe);
                chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                chooser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, new ComponentName[]{new ComponentName(MainActivity.this, MainActivity.class)}); // not back to ourselves
                ui.post(() -> {
                    try { startActivity(chooser); cb(id, "ok", ""); } catch (Exception e) { cb(id, "error", "no app can receive this file"); }
                });
            } catch (Exception e) { cb(id, "error", String.valueOf(e.getMessage())); }
        }

        /** Colour of the status and navigation bar areas, so they match the app's theme. */
        @JavascriptInterface
        public void setBars(String color, boolean light) { ui.post(() -> applyBars(color, light)); }
    }

    // ---------- results from pickers ----------
    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == REQ_OPEN) {
            Uri[] r = null;
            if (res == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    ClipData c = data.getClipData();
                    r = new Uri[c.getItemCount()];
                    for (int k = 0; k < r.length; k++) r[k] = c.getItemAt(k).getUri();
                } else if (data.getData() != null) r = new Uri[]{data.getData()};
            }
            if (fileCb != null) fileCb.onReceiveValue(r);
            fileCb = null;
            return;
        }
        if (req == REQ_SAVE) {
            final String id = saveId;
            final byte[] bytes = saveBytes;
            saveId = null; saveBytes = null;
            if (res != RESULT_OK || data == null || data.getData() == null || bytes == null) { cb(id, "cancel", ""); return; }
            final Uri u = data.getData();
            new Thread(() -> {
                try (OutputStream o = openForWrite(u)) { o.write(bytes); cb(id, "ok", ""); }
                catch (Exception e) { cb(id, "error", String.valueOf(e.getMessage())); }
            }).start();
            return;
        }
        super.onActivityResult(req, res, data);
    }

    OutputStream openForWrite(Uri u) throws IOException {
        try { return getContentResolver().openOutputStream(u, "wt"); } catch (Exception e) { return getContentResolver().openOutputStream(u, "w"); }
    }

    // ---------- "Open with" and "Share to" ----------
    @Override
    protected void onNewIntent(Intent it) {
        super.onNewIntent(it);
        if (Flavor.onNewIntent(this, it)) return; // the sideload build's installer callback
        handleIntent(it);
    }

    @SuppressWarnings("deprecation")
    void handleIntent(Intent it) {
        if (it == null) return;
        String a = it.getAction();
        final List<Uri> uris = new ArrayList<>();
        if (Intent.ACTION_VIEW.equals(a) && it.getData() != null) uris.add(it.getData());
        else if (Intent.ACTION_SEND.equals(a)) {
            Object o = it.getParcelableExtra(Intent.EXTRA_STREAM);
            if (o instanceof Uri) uris.add((Uri) o);
        } else if (Intent.ACTION_SEND_MULTIPLE.equals(a)) {
            ArrayList<Uri> l = it.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            if (l != null) uris.addAll(l);
        }
        if (uris.isEmpty()) return;
        new Thread(() -> {
            for (Uri u : uris) copyIncoming(u);
            ui.post(() -> web.evaluateJavascript("window.tcNativeIncoming&&tcNativeIncoming()", null));
        }).start();
    }

    void copyIncoming(Uri u) {
        String name = null;
        try (Cursor c = getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst() && !c.isNull(0)) name = c.getString(0);
        } catch (Exception ignored) { }
        if (name == null) name = u.getLastPathSegment();
        if (name == null) name = "drawing";
        File dir = new File(getCacheDir(), "shared");
        dir.mkdirs();
        int n;
        synchronized (incoming) { n = sharedSeq++; }
        File f = new File(dir, String.valueOf(n));
        try (InputStream in = getContentResolver().openInputStream(u); OutputStream out = new FileOutputStream(f)) {
            if (in == null) throw new IOException("no data");
            byte[] buf = new byte[65536];
            int k;
            while ((k = in.read(buf)) > 0) out.write(buf, 0, k);
            synchronized (incoming) { incoming.add(new String[]{name, BASE + "shared/" + n}); }
        } catch (Exception e) {
            Log.w(TAG, "could not read " + u + ": " + e);
            f.delete();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
        Flavor.onResume(this);
    }

    @Override
    protected void onPause() {
        web.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }

    // ---------- back button ----------
    void onBack() {
        // The page handles Back (panels, tools, then the drawing → home); at home with nothing open the app goes to the background.
        web.evaluateJavascript("(window.tcNativeBack&&tcNativeBack())?1:0", v -> {
            if (!"1".equals(v)) moveTaskToBack(true);
        });
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() { onBack(); } // Android 12 and older (13+ uses the callback registered in onCreate)

    static void clearDir(File d) {
        File[] l = d.listFiles();
        if (l != null) for (File f : l) f.delete();
    }
}
