<!--
  Copyright (C) 2026 FairPhone B.V.

  SPDX-FileCopyrightText: 2026. FairPhone B.V.

  SPDX-License-Identifier: EUPL-1.2
-->

# Gradle developer build

Soong remains the authoritative build used to package this privileged app into the Fairphone system
image. The Gradle build is a developer workflow: it compiles an APK signed with the public AOSP test
key, which installs on a development device running a test-keys system image.

Gradle builds are only ever signed with the AOSP test key. The build and the setup script check the
certificate fingerprint and refuse any other key. Never use the Fairphone release keys here.

## Requirements

- JDK 21.
- Android SDK Platform 37 and Build Tools installed; set `ANDROID_HOME` or `ANDROID_SDK_ROOT`.
- A Fairphone device running a **test-keys** system image, with USB debugging enabled. See
  [Device requirements](#device-requirements).
- The artifacts bundle for that system image (see below). You do not need an AOSP checkout.

## Prepare the artifacts

The build needs five files that are not in Git:

| File | What it is |
|---|---|
| `framework-minus-apex.jar` | Framework API classes, from the system image build |
| `framework-connectivity.jar` | Connectivity module API classes, from the same build |
| `framework-permission-s.jar` | Permission module API classes, from the same build |
| `aosp-test-key.pk8` | AOSP test key, private key (public in AOSP, not secret) |
| `aosp-test-key.x509.pem` | AOSP test key, certificate (SHA-256 starts with `C8:A2:E9`) |

The jars must come from the same build as the system image on your device. If they come from a
different build, the app can crash at runtime. They come from an internal build, so do not share
them outside Fairphone.

### From an artifacts bundle

Get the bundle for the system image on your device from the person who built it. Unpack it in a
directory outside this repository and run:

```bash
tools/gradle/prepare-gradle-artifacts.sh --artifacts-dir /path/to/bundle
```

The script needs `openssl` and `keytool` (from the JDK). It works on Linux and macOS.

### From a built AOSP tree

Whoever builds the test-keys system image can set up a checkout directly:

```bash
tools/gradle/prepare-gradle-artifacts.sh --tree /path/to/aosp
```

The script takes the jars from `out/target/common/obj/JAVA_LIBRARIES/` and the AOSP test key from
`build/make/target/product/security/platform.*` (AOSP names it after the system UID). To make a
bundle, copy those files into one directory under the names in the table above.

### Result

The script writes the jars to `libs/platform-api/` and creates `keystore/testkey.keystore`. Git ignores
both. The keystore password defaults to `android`; to use another one, set
`TESTKEY_KEYSTORE_PASSWORD` when running the script and Gradle. The script never modifies
`AndroidManifest.xml`; Gradle creates a generated copy without the Soong-required `package` attribute
under `build/`.

## Build and install

```bash
./gradlew assembleDebug
./gradlew installDebug
```

The debug variant uses the application ID `com.fairphone.settings.switchbutton.dev` and the version
suffix `-dev`, so `installDebug` installs next to the preinstalled app instead of replacing it. The
framework binds to the package `com.fairphone.settings.switchbutton`, so hardware switch events never
reach the dev app; use `installRelease` to test the switch.

`installRelease` keeps the production application ID and installs over the preinstalled app. This
works because a test-keys system image signs that app with the same AOSP test key. Apart from the debug suffixes, the Gradle APK uses the same shared system UID, version,
manifest, resources, and AIDL sources. Platform privileges are still granted by the system image;
Gradle cannot make a regular device privileged or change its permission allowlists.

If `keystore/testkey.keystore` is missing, Gradle warns and signs with the Android debug key. Such an
APK compiles but cannot be installed: both variants use the shared system UID, which only accepts the
key of the system image, so installs fail with `INSTALL_FAILED_SHARED_USER_INCOMPATIBLE`.

### Device requirements

- The device must run a **test-keys** system image: `adb shell getprop ro.build.tags` prints
  `test-keys`. Devices with release keys (`release-keys`) refuse Gradle builds; use a different
  device or have it flashed with a test-keys image.
- The keystore holds the AOSP test key. Gradle checks this on every build; to check by hand:

  ```bash
  keytool -list -v -keystore keystore/testkey.keystore -storepass android | grep SHA256
  ```

- For `installRelease`, `versionCode` (in `gradle/libs.versions.toml`) must be greater than or
  equal to the versionCode of the app in the system image. Check it with
  `adb shell dumpsys package com.fairphone.settings.switchbutton | grep versionCode`.

### Troubleshooting

- `INSTALL_FAILED_UPDATE_INCOMPATIBLE` or `INSTALL_FAILED_SHARED_USER_INCOMPATIBLE`: the device does
  not run a test-keys image, or the keystore is missing. Check both as described above.
- `... does not hold the AOSP test key`: the keystore was made from another key. Recreate it with
  the setup script from the AOSP test key.
- `INSTALL_FAILED_VERSION_DOWNGRADE`: raise `versionCode` to at least the device's value.
- `NoSuchMethodError` or `NoSuchFieldError` at runtime: the framework jars in `libs/platform-api/`
  do not match the system image. Get jars from the same build as the image on the device.
- To restore the version shipped in the system image after `installRelease`, remove the update:

  ```bash
  adb uninstall com.fairphone.settings.switchbutton
  ```

  For a system app this removes only the installed update; the preinstalled APK stays. Remove the
  debug variant with `adb uninstall com.fairphone.settings.switchbutton.dev`.

## Relationship to Soong

The Gradle setup mirrors the source set and dependencies in `Android.bp` for local development; it
does not replace Soong, produce the system image, grant privileged permissions, or validate the
device integration. Keep the Gradle catalog and Soong `static_libs` aligned when dependencies change,
and keep SDK levels and version metadata aligned with the current Soong package. This branch uses API
37 and versionCode `37`; `versionName` comes from `AndroidManifest.xml`. Verify the system integration with the Soong build:

```bash
m SwitchButtonSettings_dev SwitchButtonSettings-aidl \
  privapp_permissions_SwitchButtonSettings_dev default_permissions_SwitchButtonSettings_dev
```