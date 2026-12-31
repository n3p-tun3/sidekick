package io.github.n3p_tun3.sidekick;

import android.content.Context;

import java.util.Set;

public record GuardState(boolean hasPermission, boolean hasUsageAccess, boolean setupDone, boolean devOn, boolean adbOn, boolean wifiAdbOn,
                         String hiddenFor, Set<String> protectedApps, boolean toggleAdb, boolean toggleWifiAdb, Set<String> pausedServices,
                         Set<String> enabledServices, boolean suggestPausing) {
    static GuardState read(Context c) {
        return new GuardState(Guard.hasPermission(c), Guard.hasUsageAccess(c), Guard.setupDone(c), Guard.devOptionsOn(c),
                Guard.adbOn(c), Guard.wifiAdbOn(c), Guard.hiddenFor(c), Guard.protectedPackages(c), Guard.toggleAdb(c), Guard.toggleWifiAdb(c),
                Guard.pausedServices(c),
                Guard.enabledServices(c), Guard.suggestPausing(c));
    }
}
