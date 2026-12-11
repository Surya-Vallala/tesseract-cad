package co.tesseractstudio.cad;

import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/**
 * SIDELOAD BUILD ONLY. Downloads a newer Tesseract CAD APK (from the address the page gives, https only), checks its
 * SHA-256 and package name, and hands it to Android's installer. The Google Play build does not contain this class:
 * Play delivers updates, and the Play manifest has neither INTERNET nor REQUEST_INSTALL_PACKAGES.
 */
class Updater {
    static final String ACTION_INSTALL_STATUS = "co.tesseractstudio.cad.INSTALL_STATUS";

    final MainActivity a;
    String updateId; File updateApk; volatile boolean updateCancelled; boolean waitingForInstallPermission;

    Updater(MainActivity activity) { a = activity; }

    void startUpdate(final String id, final String url, final String sha256, final long size) {
        updateId = id;
        updateCancelled = false;
        new Thread(() -> {
            File dir = new File(a.getCacheDir(), "update");
            dir.mkdirs();
            File f = new File(dir, "update.apk");
            f.delete();
            try {
                if (!url.startsWith("https://")) throw new IOException("updates must come over https");
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(20000);
                c.setReadTimeout(30000);
                c.setInstanceFollowRedirects(true);
                int code = c.getResponseCode();
                if (code != 200) throw new IOException("the server answered " + code);
                long total = c.getContentLengthLong();
                if (total <= 0) total = size;
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                long done = 0, last = 0;
                try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(f)) {
                    byte[] buf = new byte[65536];
                    int k;
                    while ((k = in.read(buf)) > 0) {
                        if (updateCancelled) throw new InterruptedIOException("cancelled");
                        out.write(buf, 0, k);
                        md.update(buf, 0, k);
                        done += k;
                        long now = SystemClock.uptimeMillis();
                        if (now - last > 150) { last = now; a.cb(id, "progress", done + "/" + total); }
                    }
                }
                a.cb(id, "progress", done + "/" + total);
                StringBuilder hex = new StringBuilder();
                for (byte x : md.digest()) hex.append(String.format("%02x", x));
                if (sha256 != null && !sha256.isEmpty() && !sha256.equalsIgnoreCase(hex.toString())) throw new IOException("the download was damaged (checksum mismatch)");
                PackageInfo pi = a.getPackageManager().getPackageArchiveInfo(f.getPath(), 0);
                if (pi == null || !a.getPackageName().equals(pi.packageName)) throw new IOException("the download is not a Tesseract CAD update");
                a.ui.post(() -> installOrAsk(id, f));
            } catch (InterruptedIOException e) {
                f.delete();
                a.cb(id, "cancel", "");
            } catch (Exception e) {
                f.delete();
                a.cb(id, "error", e.getMessage() == null ? e.toString() : e.getMessage());
            }
        }).start();
    }

    void installOrAsk(String id, File f) {
        if (!a.getPackageManager().canRequestPackageInstalls()) {
            // Android asks once: "Allow from this source" for Tesseract CAD. We carry on in onResume.
            updateApk = f;
            waitingForInstallPermission = true;
            a.cb(id, "need-permission", "");
            try { a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.getPackageName()))); }
            catch (Exception e) { waitingForInstallPermission = false; a.cb(id, "error", "Android's settings page could not be opened"); }
            return;
        }
        commitInstall(id, f);
    }

    void commitInstall(final String id, final File f) {
        new Thread(() -> {
            try {
                PackageInstaller pi = a.getPackageManager().getPackageInstaller();
                PackageInstaller.SessionParams p = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                p.setAppPackageName(a.getPackageName());
                p.setSize(f.length());
                int sid = pi.createSession(p);
                try (PackageInstaller.Session s = pi.openSession(sid)) {
                    try (OutputStream out = s.openWrite("base.apk", 0, f.length()); InputStream in = new FileInputStream(f)) {
                        byte[] buf = new byte[65536];
                        int k;
                        while ((k = in.read(buf)) > 0) out.write(buf, 0, k);
                        s.fsync(out);
                    }
                    Intent st = new Intent(a, MainActivity.class).setAction(ACTION_INSTALL_STATUS).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
                    PendingIntent pend = PendingIntent.getActivity(a, sid, st, flags);
                    s.commit(pend.getIntentSender());
                }
                a.cb(id, "installing", "");
            } catch (Exception e) {
                a.cb(id, "error", "Android's installer refused the update: " + e.getMessage());
            }
        }).start();
    }

    @SuppressWarnings("deprecation")
    void onInstallStatus(Intent it) {
        int st = it.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Object o = it.getParcelableExtra(Intent.EXTRA_INTENT);
            if (o instanceof Intent) {
                try { a.startActivity((Intent) o); } catch (Exception e) { a.cb(updateId, "error", "the installer could not be opened"); }
            }
        } else if (st == PackageInstaller.STATUS_SUCCESS) {
            a.cb(updateId, "ok", "");
        } else if (st == PackageInstaller.STATUS_FAILURE_ABORTED) {
            a.cb(updateId, "cancel", "");
        } else {
            String m = it.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
            a.cb(updateId, "error", m == null ? "the installer stopped (code " + st + ")" : m);
        }
    }

    /** Called from MainActivity.onResume: carries on after Android's "Allow from this source" page. */
    void onResume() {
        if (waitingForInstallPermission) {
            waitingForInstallPermission = false;
            File f = updateApk;
            updateApk = null;
            if (f != null && a.getPackageManager().canRequestPackageInstalls()) commitInstall(updateId, f);
            else if (f != null) a.cb(updateId, "error", "Installing updates wasn't allowed. Turn on \"Allow from this source\" for Tesseract CAD and try again.");
        }
    }
}
