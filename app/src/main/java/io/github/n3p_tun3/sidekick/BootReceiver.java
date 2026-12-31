package io.github.n3p_tun3.sidekick;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * A restart or an app update ends the watcher, so whatever was off for a protected app has to come back here.
 * Something the user switched off by hand has no app and stays off.
 */
public final class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String action = i.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action) && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) return;
        if (Guard.hiddenFor(c) != null) Guard.restore(c);
    }
}
