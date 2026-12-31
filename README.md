# Sidekick

Some apps, banking apps especially, refuse to open while Android's developer options are on, or
while an accessibility service they don't recognise is running. That means turning things off in
Settings, opening the app, doing what you came for, then turning them back on. Every time.

Sidekick does that for you. Open a protected app through Sidekick (or a home screen shortcut it
makes) and it turns those off **before** the app starts, then turns them back on when you leave.

<p>
  <img src="docs/screenshots/home.png" width="240" alt="Home screen">
  <img src="docs/screenshots/setup.png" width="240" alt="Setup screen">
  <img src="docs/screenshots/settings.png" width="240" alt="Settings screen">
</p>

## Features

- **Protected apps:** pick the apps that complain about developer options.
- **Home screen shortcuts** that open an app with developer options already off.
- **Turns them back on automatically** when you leave the app (uses Usage Access).
- **Optionally turns off USB debugging and wireless debugging (Android 11+) too**, since some apps check those as well.
- **Pauses accessibility services** you choose. Nothing is paused unless you pick it, and services
  that came with the phone, like TalkBack, are left alone.
- **Quick Settings tile** for a one-tap manual switch.
- Puts your settings back exactly as they were.
- **No accessibility service of its own.** Banking apps often refuse to run next to one.
- No internet permission, no tracking.

## Install

1. Download the APK from [Releases](../../releases) (or build it, see below) and install it.
2. Connect your phone to a computer with USB debugging on, and grant the one permission
   Android only allows over adb:

   ```bash
   adb shell pm grant io.github.n3p_tun3.sidekick android.permission.WRITE_SECURE_SETTINGS
   ```

3. Optional, so developer options come back on by themselves when you leave an app.
   You can also allow this from Sidekick's setup screen:

   ```bash
   adb shell appops set io.github.n3p_tun3.sidekick GET_USAGE_STATS allow
   ```

4. Open Sidekick, tap **Add app**, and add a home screen shortcut for it.
   Open the app from that shortcut from now on.

If an app complains about an accessibility service, open **Settings > Accessibility services** in
Sidekick and switch on the ones to pause.

## How it works

Developer options, USB debugging and wireless debugging (Android 11+) are the global settings
`development_settings_enabled`, `adb_enabled` and `adb_wifi_enabled`. Running accessibility services
are listed in the secure setting `enabled_accessibility_services`. Apps can't change any of them
unless they hold `WRITE_SECURE_SETTINGS`, which can only be granted over adb.

- `LaunchActivity` is what the shortcuts open. It saves the current values, switches
  everything off, starts the watcher, waits for paused services to stop, then launches the real app.
- `WatchService` is a foreground service that checks Usage Access once a second. When the
  protected app has been in front and a different app comes to the front, it restores the
  saved values. Its notification has a **Turn back on** button for doing it by hand.
- `BootReceiver` restores the saved values if the phone restarts while a protected app is open.
- `DevTileService` is the Quick Settings tile.
- `Guard` holds the save/restore logic. The state is kept in SharedPreferences, so it survives
  the app being killed.
- The UI is plain Java views in `ui/`, on top of cells and controls from Telegram for Android in
  `org/telegram`.

## Limits

- Opening the app from its normal icon skips Sidekick. Use the shortcut, the in-app list or the tile.
- If the app sends you to another app (a browser for a login, for example), Sidekick treats
  that as leaving and turns everything back on.
- With USB or wireless debugging turned off, any adb or Shizuku connection over it drops while the app is open.
- On a Wi-Fi network you haven't chosen to always allow, Android asks again when wireless debugging comes back on.
- A paused accessibility service does nothing until you leave the protected app.
- An app could detect developer mode some other way. Sidekick only changes the real settings.

## Build

Requires JDK 17 and the Android SDK.

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The debug build installs next to the release one as `io.github.n3p_tun3.sidekick.debug`, so use that
name in the adb commands above. Its setup screen shows them with the right name.

## License

Sidekick's own code is [MIT](LICENSE). The files under `app/src/main/java/org/telegram`, and the
`greydivider`, `header_shadow` and `menu_shadow` images, come from
[Telegram for Android](https://github.com/DrKLO/Telegram) and are under
[GPL v2 or later](LICENSES/GPL-2.0.txt), so an APK built from this repository is distributed under
the GPL as a whole.
