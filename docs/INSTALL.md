<div align="center">
  <a href="../README.md"><img src="assets/icon.svg" alt="Inlay" height="44"></a>
</div>

# Install and update Inlay

Inlay is not on Google Play. You install it from an APK file. Inlay needs
Android 12 or later. This guide tells you how to install it, how to update
it, and how to make the release key.

## F-Droid or GitHub

Inlay has two builds. They do the same work.

- The **F-Droid** build comes from F-Droid, which updates it. It has no update
  check of its own.
- The **GitHub** build comes from the releases on GitHub. It checks for a new
  release each day, and installs it when you tap the notification.

The two builds have different signing keys. To change from one to the other,
first share your widgets as files, then uninstall Inlay, install the other
build, and import the files.

## Which APK to use

Each release on GitHub has four APK files:

| File | Use it for |
|---|---|
| `app-arm64-v8a-release.apk` | Most phones. Use this file if you are not sure. |
| `app-armeabi-v7a-release.apk` | Old 32-bit phones. |
| `app-x86_64-release.apk` | Emulators and some Chromebooks. |
| `app-universal-release.apk` | All devices. This file is the largest. |

If the phone shows "App not installed" for the arm64 file, use the universal
file.

## Check the APK

The release key of the GitHub build signs each APK. This is the SHA-256
fingerprint of its certificate:

```text
31:58:18:7B:12:AF:CC:65:E9:E4:07:66:6C:03:11:9A:3F:41:61:B2:6B:C3:09:0D:EC:6F:4C:4B:D6:62:78:B5
```

To check an APK on a computer with the Android SDK, run this command:

```bash
apksigner verify --print-certs app-arm64-v8a-release.apk
```

The line `certificate SHA-256 digest` must show the same value, without the
colons. If the value is different, do not install the APK. Android also
refuses an update with a different key.

## Install for the first time

1. Send the APK to the phone. Use a cable, a cloud drive, or a message to
   yourself.
2. On the phone, open the APK file.
3. Android asks for permission to install unknown apps from that app (for
   example Files or Chrome). Tap **Settings**, turn on **Allow from this
   source**, and go back.
4. Tap **Install**.
5. Open Inlay, choose a widget, and tap **Place on home screen**.

Google Play Protect can show a warning, because the app is not from Google
Play. Tap **More details**, then **Install anyway**.

## Update

Inlay updates itself. Once each day it asks GitHub for the newest release. On
Wi-Fi it downloads the APK for your phone, and a notification says that the
update is ready. Tap the notification. The first time, Android asks you to let
Inlay install apps: turn on **Allow from this source** and go back. Android
then asks you to confirm the update. After Inlay installed one update, Android
can install the later updates with no question.

The **Updates** section at the end of the Inlay screen has **Check now**, the
notes of a new release, and the switches that turn off the daily check or the
Wi-Fi rule.

Android installs an update only when the new APK has the same signature as
the installed APK. If the key changes, Android refuses the update. Then you
must remove the app and install it again. Your widgets are in the app, so they
go with it.

The F-Droid build has no updater. F-Droid updates it.

## Permissions and network

Inlay asks for each permission only when a widget needs it.

| Feature | What Inlay asks for | When |
|---|---|---|
| Calendar | Read the calendars | You place a widget that reads `calendar`. |
| Now playing | Notification access | You place a widget that reads `media`. Inlay reads no notification. It uses the access only to see the media sessions. |
| Weather | The network | You turn weather on in **Weather** and choose a place. Inlay sends only that place to Open-Meteo. |
| Plugins | Nothing | You turn a plugin on in **Plugins**. A plugin is a separate app with its own permissions. |

Inlay never asks for your location. It has no account and no analytics.

## The release key

### Without a key

If the project has no release key, the release build uses the debug key of
the computer that builds it. That APK installs and works. But only the same
computer can build updates for it. Make a release key before you give the app
to other people.

### Make a key one time

Run this command in the project folder. It asks for two passwords and your
name. Keep the passwords in a safe place.

```bash
keytool -genkeypair -v -keystore inlay-release.jks -alias inlay -keyalg RSA -keysize 4096 -validity 10000
```

Then make the file `keystore.properties` in the project folder:

```properties
storeFile=inlay-release.jks
storePassword=the store password
keyAlias=inlay
keyPassword=the key password
```

Git does not keep `keystore.properties` or `*.jks` files. The `.gitignore`
file stops them. Keep a copy of both files outside the computer. If you lose
the key, you cannot update the installed apps.

A build server can use environment variables in place of the file:
`INLAY_STORE_FILE`, `INLAY_STORE_PASSWORD`, `INLAY_KEY_ALIAS`, and
`INLAY_KEY_PASSWORD`.

### Let GitHub build the release

The CI workflow builds the signed release APKs after each push, when the
repository has the release key in its secrets. Set the four secrets one time.
Run these commands in the project folder, after you make the key. Each command
asks for the value, so the password does not go into the shell history.

```bash
base64 -i inlay-release.jks | gh secret set INLAY_KEYSTORE_BASE64
```

```bash
gh secret set INLAY_STORE_PASSWORD
```

```bash
gh secret set INLAY_KEY_PASSWORD
```

```bash
gh secret set INLAY_KEY_ALIAS --body inlay
```

Then:

- After a push to a branch, open the run in the **Actions** tab. The APKs are
  in the artifact `inlay-release-apks`.
- After a push of a version tag, GitHub makes a release with the APKs. The
  steps are in [releasing.md](releasing.md).

Without the secrets, the release job builds nothing and shows a warning. An
APK with a random CI key cannot update the app on a phone.

### Build the release on your computer

```bash
./gradlew :app:assembleGithubRelease
```

The APKs are in `app/build/outputs/apk/github/release/`.
