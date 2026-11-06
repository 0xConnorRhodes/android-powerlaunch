# PowerLaunch (a.k.a. "Power Tap")

Remap **power-button double-tap** so it opens any app with crDroid 16 / Android 16
(verified on crDroid 16) — no framework patching needed.

## How it works (verified against a public crDroid 16 (Android 16) build)

* Double-tap power is handled in the framework by
  `com.android.server.GestureLauncherService` (`/system/framework/services.jar`).
  On this ROM, `config_doubleTapPowerGestureMode = 2` (multi-target), so the
  gesture can be set to **Camera** or **Wallet**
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

Open in Android Studio and Build → Build APK(s), or with a local SDK:

    ./gradlew assembleDebug

Install: `adb install app-debug.apk` (or however you sideload).

## Setup

1. Open **Power Tap** from the launcher and tap the app you want
   double-tap-power to launch. (You can change it any time.)
2. Make it the default camera app. Either:
   * Settings → Apps → Default apps → **Camera app** → Power Tap, or
   * from a root shell / adb:
       su -c 'cmd role add-holder android.app.role.CAMERA dev.connor.powerlaunch'
     (If a camera is already the holder, the Settings UI path is easiest, or
     `cmd role remove-holder android.app.role.CAMERA <old.pkg>` first.)
3. Make sure the gesture is enabled and pointed at the camera action:
   * Settings → System → Gestures → double-tap power → choose **camera**.
   * Sanity check over adb:
       adb shell settings get secure camera_double_tap_power_gesture_disabled  # want 0
       adb shell settings get secure double_tap_power_button_gesture_enabled   # want 1
       adb shell settings get secure double_tap_power_button_gesture           # want 0 (= camera)
       adb shell cmd role holders android.app.role.CAMERA
4. Test the whole chain without tapping:
       adb shell am start -a android.media.action.STILL_IMAGE_CAMERA_SECURE
   Then double-tap the power button — screen on, off, or locked — and enjoy.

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
  long-press still opens the power menu (and crDroid's long-press torch option
  still works).
* Revert at any time: set the Camera app back in Default apps, then uninstall.

## If the target app is your own app

You don't need this forwarder at all — add these intent-filters to its main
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
of the camera intent) and shipping it as a recovery-flashable module (also neutralizing
`/system/framework/oat/arm64/services.odex|vdex` so ART falls back to the jar).
Riskier and lost on ROM updates; the camera-role approach above needs none of that.
