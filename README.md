![FocusWright: a free, open-source Android app with no ads, no paywalls and no account. In development.](assets/banner.png)

# FocusWright

A free, open-source focus timer for Android, part of [Plainwright](https://plainwright.app): everyday apps with no ads, no paywalls and no account.

> **Status: in development, version 0.2.0.** Signed APKs are on the [Releases](https://github.com/Plainwright/focuswright/releases) page. The timer with short and long breaks, counting up, closing other apps, a daily goal, names and tags, notifications, a home screen widget, a big clock, sounds, timers to keep, a backup file, and statistics by week, month and year work. The features below are the plan and may change before release.
> To hear when it's out, join the list at [plainwright.app](https://plainwright.app/#join).

FocusWright helps you put the phone down and work. Start a timer, and when it ends, take the break it offers. Stats show where your time went.

It's an alternative to apps like Forest, Focus To-Do.

## Planned features

- Focus timer: 25 minutes with a 5-minute break, or your own times
- Closing apps you choose during a session, only if you want it
- Tags such as Study, Work or Reading
- Statistics by week, month and year, and a daily goal
- Calm sounds, made on the phone
- A backup file you keep yourself, and your sessions as a table
- Share a task from TaskWright to start a session about it
- No ads, before, during or after a session

## Permissions

Only what ringing on time needs, and never internet access:

- **Notifications** (Android 13 and newer): asked with your first session, for the count-down and the bell at the end. Say no and the timer still works, but can't ring.
- **Exact alarms**: never asked; they make it ring on the second.

- **Foreground service**: never asked; it keeps a sound playing, if you chose one, while another app is open.

Closing other apps is optional, and off until you switch it on. It needs two more, which you give yourself in Android's settings:

- **Usage access**: to see which app is open.
- **Display over other apps**: to show a screen in front of the ones you picked.

FocusWright uses them only while a session runs. What it sees isn't kept, and without internet access it can't go anywhere.

## Requirements

Android 9 or newer.

## Build it yourself

You need JDK 17 and the Android SDK (Android Studio includes both).
The shared Plainwright code lives in the `common/` folder as a git submodule, so clone with `--recursive`:

```
git clone --recursive https://github.com/Plainwright/focuswright.git
cd focuswright
./gradlew assembleDebug
```

On Windows use `gradlew.bat assembleDebug`. The app is written to `app/build/outputs/apk/debug/`.
If you cloned without `--recursive`, run `git submodule update --init` first.

`./gradlew assembleRelease` builds the smaller release version. Without a signing key it makes an unsigned APK in
`app/build/outputs/apk/release/`, which is how F-Droid builds it too. Signed releases use the project's own key, which
is never in this repo: Gradle reads where it is and its passwords from four Gradle properties or environment
variables, `PW_KEYSTORE_PATH` (the full path to the keystore file), `PW_KEYSTORE_PASS`, `PW_KEY_ALIAS` and `PW_KEY_PASS`.

Every push and pull request is also built, tested and linted on GitHub Actions; the debug APK is attached to each run.
Pushing a version tag such as `v0.1.0` drafts a GitHub release with the signed APK and its SHA-256 checksum.

## What changed

See [CHANGELOG.md](CHANGELOG.md). Each version lists what was added, changed and removed.

## Guide

What it is planned to do, step by step: [plainwright.app/guide#focuswright](https://plainwright.app/guide#focuswright)

## Licence

FocusWright is free software under the [GNU General Public License v3.0](LICENSE).

## Contact

hello@plainwright.app
