# PowerLaunch (a.k.a. "Power Tap")

Remap the **power-button double-tap** so that it opens any app you
pick, on Android 16, with no framework patching needed. Verified on a
crDroid 16 (Android 16) build.

## How it works

* Double-tap power is handled in the framework by
  `com.android.server.GestureLauncherService` (`/system/framework/services.jar`).
  On Android 16 the `config_doubleTapPowerGestureMode = 2` (multi-target)
  overlay lets the gesture be set to **Camera** or **Wallet**
  (Settings → System → Gestures → double-tap power). There is no native
  "launch arbitrary app" option, and the hardware-key remap lists
  (`hardware_keys_*`) don't apply to the power key's double-tap.
* When the gesture fires, SystemUI receives `onCameraLaunchGestureDetected()` and
  sends `android.media.action.STILL_IMAGE_CAMERA` (or `..._STILL_IMAGE_CAMERA_SECURE`
  when locked), which resolves to the **default camera app** (the
  `android.app.role.CAMERA` role holder).
* So: install an invisible app that claims to be a camera, gets set as the default
  camera, and forwards the launch to any app you pick. This app is that forwarder.

## Build

JDK 17, Android Gradle Plugin 8.7.3, compileSdk 36. With a local SDK:

    ./gradlew assembleDebug

Or with Nix, which pins the JDK and the SDK pieces:

    nix-shell --run './gradlew :app:assembleDebug'

APK out: `app/build/outputs/apk/debug/app-debug.apk`. Install it with
`adb install`.

The version lives in `version.properties` (`versionCode` /
`versionName`), which is deliberately untracked: it changes every
release and must not dirty the tree. Fresh checkouts build as version
1, which is fine for local use; the maintainer's release script stamps
the version before each build.

## Setup

1. Open **Power Tap** from the launcher and tap the app you want
   double-tap-power to launch. (You can change it any time.)
2. Make it the default camera app. Either:
   * Settings → Apps → Default apps → **Camera app** → Power Tap, or
   * from adb, on ROMs that allow manual role assignment (crDroid does;
     stock Android may refuse with "Unknown role" and only the Settings
     path works):
       adb shell cmd role add-holder android.app.role.CAMERA dev.connor.powerlaunch
     (If a camera is already the holder, the Settings UI path is easiest, or
     `cmd role remove-holder android.app.role.CAMERA <old.pkg>` first. Some
     builds spell the subcommand `add-role-holder` / `remove-role-holder`.)
3. Make sure the gesture is enabled and pointed at the camera action:
   * Settings → System → Gestures → double-tap power → choose **camera**.
   * Sanity check over adb:
       adb shell settings get secure camera_double_tap_power_gesture_disabled  # want 0
       adb shell settings get secure double_tap_power_button_gesture_enabled   # want 1
       adb shell settings get secure double_tap_power_button_gesture           # want 0 (= camera)
       adb shell cmd role holders android.app.role.CAMERA
4. Test the whole chain without tapping:
       adb shell am start -a android.media.action.STILL_IMAGE_CAMERA_SECURE
   Then double-tap the power button, screen on, off, or locked.

## Notes / caveats

* Because this occupies the "camera" role, **every** system camera shortcut now
  opens your chosen app: double-tap power *and* the lock-screen camera swipe.
  Launch your real camera from the launcher icon.
* When triggered from the lock screen, the forwarder shows over the keyguard, but
  the *target* app only becomes visible after you unlock, unless that app opts in
  (`setShowWhenLocked(true)` / `android:showWhenLocked`). If the target app is
  yours, add that attribute for instant display. When unlocked, it launches
  instantly.
* Normal power-button behavior is untouched: single tap still sleeps/wakes,
  long-press still opens the power menu, and the long-press torch shortcut
  (where the ROM offers one) still works.
* Revert at any time: set the Camera app back in Default apps, then uninstall.
* The chosen target is stored in the app's own private
  `SharedPreferences`. It survives app updates (install-over keeps
  app-private data), and it never leaves the device.

## If the target app is your own app

You don't need this forwarder at all. Add these intent-filters to its main
activity and set it as the default camera:

    <intent-filter>
        <action android:name="android.media.action.STILL_IMAGE_CAMERA" />
        <category android:name="android.intent.category.DEFAULT" />
    </intent-filter>
    <intent-filter>
        <action android:name="android.media.action.STILL_IMAGE_CAMERA_SECURE" />
        <category android:name="android.intent.category.DEFAULT" />
    </intent-filter>

## Alternative: true framework remap (advanced)

If you don't want to occupy the camera role, the only other hook is patching
`GestureLauncherService` in `services.jar` (launch an explicit component instead
of the camera intent) and shipping the patched jar as a recovery-flashable
root module (also neutralizing
`/system/framework/oat/arm64/services.odex|vdex` so ART falls back to the jar).
Riskier and lost on ROM updates; the camera-role approach above needs none of that.

## Licence

MIT. See [LICENSE](LICENSE).
