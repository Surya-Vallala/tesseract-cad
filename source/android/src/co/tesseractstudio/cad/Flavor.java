package co.tesseractstudio.cad;

import android.content.Intent;

/**
 * Build flavour: SIDELOAD (this file; the APK Tesseract Studio publishes itself).
 * It can check for and install its own updates, so it has the INTERNET and REQUEST_INSTALL_PACKAGES permissions.
 * The Google Play build replaces this file with android/play/src/.../Flavor.java and leaves out Updater and UpdateBridge.
 */
final class Flavor {
    private Flavor() { }

    /** May the WebView reach the network (for the update check)? */
    static final boolean NETWORK = true;

    private static Updater updater;

    /** The object the page sees as window.TCNative. */
    static Object bridge(MainActivity a) {
        updater = new Updater(a);
        return new UpdateBridge(a, updater);
    }

    /** Android's installer reporting back to us. True = handled. */
    static boolean onNewIntent(MainActivity a, Intent it) {
        if (updater != null && it != null && Updater.ACTION_INSTALL_STATUS.equals(it.getAction())) { updater.onInstallStatus(it); return true; }
        return false;
    }

    static void onResume(MainActivity a) { if (updater != null) updater.onResume(); }
}
