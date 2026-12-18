# powerlaunch (Android, plain Java)

PowerLaunch, installed as "Power Tap": an invisible camera-role
forwarder that turns the framework's double-tap-power camera gesture
into a launcher for any app the user picks. `applicationId
dev.connor.powerlaunch` is the on-device install identity (it is the
package the `android.app.role.CAMERA` role gets granted to). It must
never change, or installs stop being updates. The debug signing
keystore is the machine-level one (`~/.android/debug.keystore`); a
different key also breaks install-over updates.

## Layout

```
app/src/main/java/dev/connor/powerlaunch/
  ProxyActivity.java   # the invisible forwarder: STILL_IMAGE_CAMERA(_SECURE)
                       # intent handler, resolves the picked target package
                       # and getLaunchIntentForPackage() launches it; sets
                       # FLAG_SECURE when launched via the secure action
  ConfigActivity.java  # the visible picker: lists launcher apps, stores the
                       # chosen package in app-private SharedPreferences
                       # ("cfg" / key "target_pkg")
app/src/main/AndroidManifest.xml  # the two activities and the camera
                                  # intent-filters; <queries> for launcher apps
```

State is one SharedPreferences string (the target package). No
servers, no credentials, no sync, no telemetry, nothing baked into
the build.

## Build

JDK 17 / AGP 8.7.3 / Gradle wrapper 8.11.1 / compileSdk 36, minSdk 29.

- `./gradlew :app:assembleDebug`, or `nix-shell --run './gradlew
  :app:assembleDebug'` for the pinned JDK + SDK shell.
- Version lives in `version.properties` (gitignored): `versionCode=N`
  / `versionName=N`, read at configure time in
  `app/build.gradle.kts`. Fresh checkouts default to version 1; the
  release flow stamps it.
- `app/build.gradle.kts` also reads the optional `-Papp.sourceHash`
  property into a BuildConfig `SOURCE_HASH` canary so the release
  script can verify the built APK matches the source it was invoked
  against. Local builds default it to "dev".

## Release

Releases are built and published by the single general release
script, `bin/android-release android-powerlaunch`, from the
maintainer's central home checkout; this repo carries no release
script. The script stamps `version.properties` and the top
`CHANGELOG.org` entry, builds on the build host, verifies the APK's
package, versionCode, and signing certificate against the deployed
line, then ships a GitHub Release here. Install-over updates must
keep: the applicationId, the signing certificate, and a monotonic
versionCode.

## Checks

`scripts/bin/run-checks` is the push gate: a thin pointer to the
maintainer's central check suite (secrets scan, forbidden strings,
commit identity and message rules, never-tracked audit). It runs
automatically on every push on machines with the global pre-push
hook, and on demand for a full-history check. There is no
machine-local build config for this app (nothing private is needed to
build it); `version.properties` is the only untracked build input.
