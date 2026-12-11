package co.tesseractstudio.cad;

import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.os.Build;

import org.json.JSONObject;

import android.webkit.JavascriptInterface;

/**
 * SIDELOAD BUILD ONLY. The normal page bridge plus the methods the "Check for updates" screen uses.
 * The Play build registers the plain MainActivity.Bridge, which has none of these.
 */
class UpdateBridge extends MainActivity.Bridge {
    final MainActivity act;
    final Updater up;

    UpdateBridge(MainActivity activity, Updater updater) {
        activity.super();
        act = activity;
        up = updater;
    }

    @JavascriptInterface
    public String appInfo() {
        JSONObject o = new JSONObject();
        try {
            PackageInfo p = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
            o.put("versionName", p.versionName);
            o.put("versionCode", Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode);
            o.put("android", Build.VERSION.SDK_INT);
            o.put("debug", (act.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0);
        } catch (Exception ignored) { }
        return o.toString();
    }

    /** Download an update and hand it to Android's installer. */
    @JavascriptInterface
    public void installUpdate(String id, String url, String sha256, String size) {
        long n = 0;
        try { n = Long.parseLong(size); } catch (Exception ignored) { }
        up.startUpdate(id, url, sha256, n);
    }

    @JavascriptInterface
    public void cancelUpdate(String id) { up.updateCancelled = true; }
}
