package co.tesseractstudio.cad;

import android.content.Intent;

/**
 * Build flavour: GOOGLE PLAY. Replaces android/src/.../Flavor.java when the Play bundle is built
 * (Updater.java and UpdateBridge.java are left out of that build as well).
 * No update check, no APK download or install, no network: the manifest has no INTERNET and no REQUEST_INSTALL_PACKAGES.
 */
final class Flavor {
    private Flavor() { }

    /** The Play build never lets the WebView reach the network. */
    static final boolean NETWORK = false;

    /** The object the page sees as window.TCNative: only file, share, save and window-bar calls. */
    static Object bridge(MainActivity a) { return a.new Bridge(); }

    static boolean onNewIntent(MainActivity a, Intent it) { return false; }

    static void onResume(MainActivity a) { }
}
