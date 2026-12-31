package io.github.n3p_tun3.sidekick;

import android.Manifest;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.AppOpsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Process;
import android.provider.Settings;
import android.util.Log;
import android.view.accessibility.AccessibilityManager;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Turns off what protected apps object to (developer options, USB and wireless debugging, chosen accessibility services)
 * and puts it back. State lives in SharedPreferences, so it survives the app being killed.
 */
public final class Guard {
    private static final String TAG = "Sidekick";
    private static final String KEY_PROTECTED = "protected_packages";
    private static final String KEY_TOGGLE_ADB = "toggle_adb";
    private static final String KEY_TOGGLE_WIFI_ADB = "toggle_wifi_adb";
    private static final String KEY_SETUP_DONE = "setup_done";
    private static final String KEY_PAUSE = "pause_services";
    private static final String KEY_THEME = "theme";
    private static final String KEY_SERVICES_SEEN = "services_seen";
    private static final String KEY_HIDDEN = "hidden";
    private static final String KEY_HIDDEN_FOR = "hidden_for";
    private static final String KEY_SAVED_DEV = "saved_dev";
    private static final String KEY_SAVED_ADB = "saved_adb";
    private static final String KEY_SAVED_WIFI_ADB = "saved_wifi_adb";
    private static final String KEY_SAVED_SERVICES = "saved_services";

    private static final String DEV = Settings.Global.DEVELOPMENT_SETTINGS_ENABLED;
    private static final String ADB = Settings.Global.ADB_ENABLED;
    /** Hidden in the public SDK as Settings.Global.ADB_WIFI_ENABLED. Android 11+. */
    private static final String ADB_WIFI = "adb_wifi_enabled";
    private static final String SERVICES = Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES;

    static final Uri[] WATCHED = {
            Settings.Global.getUriFor(DEV), Settings.Global.getUriFor(ADB),
            Settings.Global.getUriFor(ADB_WIFI), Settings.Secure.getUriFor(SERVICES)
    };

    public static final int THEME_SYSTEM = 0, THEME_LIGHT = 1, THEME_DARK = 2;

    static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("guard", Context.MODE_PRIVATE);
    }

    private static Set<String> set(Context c, String key) {
        return new HashSet<>(prefs(c).getStringSet(key, Collections.emptySet()));
    }

    private static void change(Context c, String key, String item, boolean add) {
        Set<String> s = set(c, key);
        if (add) s.add(item); else s.remove(item);
        prefs(c).edit().putStringSet(key, s).apply();
    }

    public static Set<String> protectedPackages(Context c) { return set(c, KEY_PROTECTED); }
    public static void setProtected(Context c, String pkg, boolean on) { change(c, KEY_PROTECTED, pkg, on); }

    public static Set<String> pausedServices(Context c) { return set(c, KEY_PAUSE); }
    public static void setPaused(Context c, String service, boolean on) { change(c, KEY_PAUSE, service, on); }

    public static boolean toggleAdb(Context c) { return prefs(c).getBoolean(KEY_TOGGLE_ADB, true); }
    public static void setToggleAdb(Context c, boolean on) { prefs(c).edit().putBoolean(KEY_TOGGLE_ADB, on).apply(); }

    public static boolean hasWifiAdb() { return Build.VERSION.SDK_INT >= 30; }
    /** Follows the USB debugging choice until the user makes one here, so nobody who kept adb on loses it. */
    public static boolean toggleWifiAdb(Context c) { return hasWifiAdb() && prefs(c).getBoolean(KEY_TOGGLE_WIFI_ADB, toggleAdb(c)); }
    public static void setToggleWifiAdb(Context c, boolean on) { prefs(c).edit().putBoolean(KEY_TOGGLE_WIFI_ADB, on).apply(); }

    public static boolean setupDone(Context c) { return prefs(c).getBoolean(KEY_SETUP_DONE, false); }
    public static void setSetupDone(Context c, boolean done) { prefs(c).edit().putBoolean(KEY_SETUP_DONE, done).apply(); }

    public static int theme(Context c) { return prefs(c).getInt(KEY_THEME, THEME_SYSTEM); }
    static void setTheme(Context c, int theme) { prefs(c).edit().putInt(KEY_THEME, theme).apply(); }

    public static void setServicesSeen(Context c) { prefs(c).edit().putBoolean(KEY_SERVICES_SEEN, true).apply(); }

    public static boolean isHidden(Context c) { return prefs(c).getBoolean(KEY_HIDDEN, false); }
    public static String hiddenFor(Context c) { return isHidden(c) ? prefs(c).getString(KEY_HIDDEN_FOR, null) : null; }

    public static boolean hasPermission(Context c) {
        return c.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressWarnings("deprecation")
    public static boolean hasUsageAccess(Context c) {
        AppOpsManager ops = c.getSystemService(AppOpsManager.class);
        int mode = Build.VERSION.SDK_INT >= 29
                ? ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.getPackageName())
                : ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.getPackageName());
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    public static boolean devOptionsOn(Context c) { return read(c, DEV) == 1; }
    public static boolean adbOn(Context c) { return read(c, ADB) == 1; }
    public static boolean wifiAdbOn(Context c) { return hasWifiAdb() && read(c, ADB_WIFI) == 1; }

    public static Set<String> enabledServices(Context c) {
        return ServiceList.parse(Settings.Secure.getString(c.getContentResolver(), SERVICES));
    }

    /** Services that came with the phone, such as TalkBack, are never offered for pausing. */
    public static boolean isSystem(ApplicationInfo app) { return (app.flags & ApplicationInfo.FLAG_SYSTEM) != 0; }

    /** True until the user has looked at the services page, if a running service may upset a protected app. */
    static boolean suggestPausing(Context c) {
        if (prefs(c).getBoolean(KEY_SERVICES_SEEN, false)) return false;
        for (String s : ServiceList.minus(enabledServices(c), pausedServices(c))) {
            try {
                if (!isSystem(c.getPackageManager().getApplicationInfo(s.substring(0, s.indexOf('/')), 0))) return true;
            } catch (PackageManager.NameNotFoundException ignored) {}
        }
        return false;
    }

    static synchronized void hide(Context c, String forPackage) {
        if (!hasPermission(c)) return;
        SharedPreferences p = prefs(c);
        boolean again = isHidden(c);
        int dev = read(c, DEV), adb = read(c, ADB), wifi = read(c, ADB_WIFI);
        boolean adbToo = toggleAdb(c), wifiToo = toggleWifiAdb(c);
        Set<String> enabled = enabledServices(c), pause = ServiceList.common(enabled, pausedServices(c));

        // Saved before anything is switched off, so a crash half way can still be undone.
        SharedPreferences.Editor e = p.edit().putBoolean(KEY_HIDDEN, true).putString(KEY_HIDDEN_FOR, forPackage);
        // When already hidden, only what came back on since is saved again; the rest keeps its original value.
        if (!again || dev != 0) e.putInt(KEY_SAVED_DEV, dev);
        if (!again || adbToo && adb != 0) e.putInt(KEY_SAVED_ADB, adbToo ? adb : -1);
        if (!again || wifiToo && wifi != 0) e.putInt(KEY_SAVED_WIFI_ADB, wifiToo ? wifi : -1);
        Set<String> saved = again ? ServiceList.parse(p.getString(KEY_SAVED_SERVICES, null)) : Collections.emptySet();
        e.putString(KEY_SAVED_SERVICES, ServiceList.join(ServiceList.plus(saved, pause))).commit();

        if (!pause.isEmpty()) writeServices(c, ServiceList.minus(enabled, pause));
        if (adbToo && adb != 0) write(c, ADB, 0);
        if (wifiToo && wifi != 0) write(c, ADB_WIFI, 0);
        if (dev != 0) write(c, DEV, 0);
        Log.i(TAG, "hidden for " + forPackage + " (dev was " + dev + ", adb was " + adb + ", wifi adb was " + wifi + ", services paused: " + pause.size() + ")");
    }

    static synchronized void restore(Context c) {
        if (!isHidden(c) || !hasPermission(c)) return;
        SharedPreferences p = prefs(c);
        int dev = p.getInt(KEY_SAVED_DEV, 0), adb = p.getInt(KEY_SAVED_ADB, -1), wifi = p.getInt(KEY_SAVED_WIFI_ADB, -1);
        Set<String> services = new LinkedHashSet<>();
        for (String s : ServiceList.parse(p.getString(KEY_SAVED_SERVICES, null))) if (installed(c, s)) services.add(s);

        if (dev != 0) write(c, DEV, dev);
        if (adb > 0) write(c, ADB, adb);
        // Android only allows wireless debugging while developer options are on.
        if (wifi > 0 && devOptionsOn(c)) write(c, ADB_WIFI, wifi);
        if (!services.isEmpty()) writeServices(c, ServiceList.plus(enabledServices(c), services));
        p.edit().putBoolean(KEY_HIDDEN, false).remove(KEY_HIDDEN_FOR).remove(KEY_SAVED_SERVICES).remove(KEY_SAVED_WIFI_ADB).commit();
        Log.i(TAG, "restored (dev=" + dev + ", adb=" + adb + ", wifi adb=" + wifi + ", services: " + services.size() + ")");
    }

    public static synchronized void toggle(Context c) {
        if (devOptionsOn(c)) hide(c, null);
        else if (isHidden(c)) restore(c);
        else write(c, DEV, 1);
        if (!isHidden(c)) WatchService.stop(c);
    }

    /** Android unbinds services a moment after the setting changes, and apps ask which ones are bound. */
    static boolean pausedServicesStopped(Context c) {
        Set<String> paused = ServiceList.parse(prefs(c).getString(KEY_SAVED_SERVICES, null));
        if (paused.isEmpty()) return true;
        AccessibilityManager am = c.getSystemService(AccessibilityManager.class);
        for (AccessibilityServiceInfo i : am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            if (paused.contains(ServiceList.fullName(i.getId()))) return false;
        }
        return true;
    }

    private static boolean installed(Context c, String service) {
        try {
            c.getPackageManager().getServiceInfo(ComponentName.unflattenFromString(service), PackageManager.MATCH_DISABLED_COMPONENTS);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private static int read(Context c, String key) { return Settings.Global.getInt(c.getContentResolver(), key, 0); }

    private static void write(Context c, String key, int value) {
        try {
            Settings.Global.putInt(c.getContentResolver(), key, value);
        } catch (SecurityException e) {
            Log.e(TAG, "No WRITE_SECURE_SETTINGS permission", e);
        }
    }

    private static void writeServices(Context c, Set<String> services) {
        try {
            Settings.Secure.putString(c.getContentResolver(), SERVICES, ServiceList.join(services));
            Settings.Secure.putInt(c.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, services.isEmpty() ? 0 : 1);
        } catch (SecurityException e) {
            Log.e(TAG, "No WRITE_SECURE_SETTINGS permission", e);
        }
    }

    private Guard() {}
}
