# Changelog

Everything added, changed or removed in FocusWright, newest first.
Versions follow major.minor.patch.

## [0.2.0] - Unreleased

Something calm to hear, timers to keep, and more to look back on.

### Added
- **Sounds** while you focus: rain, waves, wind, fire, a deep hum, soft noise and white noise, with a volume of their own. FocusWright works
  them out as they play, so they never repeat, and there is nothing to download. They are quiet in breaks and pauses, and stop for a
  call, for music from another app, and when headphones are pulled out.
- **Timers to keep**, in Lengths: three to start with, and any lengths of your own under a name.
- **When you focus best:** your statistics show the hours of the day, and which two had the most focus.
- **A picture of the year:** every day as a small square, darker with more focus.
- **Back up and restore**, in the menu: one file with your sessions, tags and timers. Restoring adds what is missing and deletes nothing.
- **Save as a table:** all your sessions as a CSV file for a spreadsheet.

### Changed
- **A new About page** with the real icons of the Plainwright apps, Open for the ones on your phone, What's new, and Report a problem.

### Permissions
- A foreground service for playing sound, never asked and only used while a sound plays. Still no internet access.

## [0.1.0] - 2026-12-28

The first test release. The APK on the Releases page is signed and has a SHA-256 checksum next to it.

### Added
- **Close other apps.** Pick the apps that pull you away, and they stay shut while a session runs. Opening one shows how much time is left and
  what you wanted to work on. After ten seconds you can let yourself in for five minutes.
- **A daily goal,** on the days you choose, with a bar for today, a line in the chart, and how often you reached it. Nothing nags you.
- **Names for sessions.** Say what you are working on; it shows on the timer, in the notification and in your statistics. Share a task from
  TaskWright, or text from any app, and the next session is about it.

### Changed
- Selected buttons, sheets and menus are in FocusWright's own colours.

### Permissions
- Usage access and showing over other apps, both only for closing other apps. You switch them on yourself in Android's settings, and
  FocusWright uses them only while a session runs. What it sees isn't kept and never leaves the phone.
- A foreground service, never asked, for the same thing. Still no internet access.

## [0.0.5] - 2026-12-28

### Added
- A home screen widget: the time, today's total, and buttons for Start, Pause and Stop. Add it from the menu, or from the home screen. It
  counts without waking the phone.
- With the widget on the home screen, a running session rings on time after the phone restarts, even when the app wasn't opened.

### Permissions
- The same as before.

## [0.0.4] - 2026-12-28

### Fixed
- With the phone on its side, Start was below the edge of the screen. The ring now stands next to the buttons.
- A session from an earlier day could not be deleted, such as one that counted up and was forgotten. Statistics now lists the week's sessions.
- Some of the days under the month chart were cut off.
- The notification of a session that counts up says Finish, as the app does.

### Changed
- Deleting a session can be undone.
- The big clock moves a little every minute, so that it doesn't wear the screen.
- Whole hours are written as "2 h".

## [0.0.3] - 2026-12-27

### Added
- Statistics by week, month and year: a chart, the total, the average for the days you focused, and how the time splits over your tags.
- Count up: sessions that go on until you finish them, for work that doesn't fit 25 minutes. Switch it on under Lengths.
- Big clock: only the time, as large as fits, with the screen kept on. For a phone standing on the desk.

### Permissions
- The same as in 0.0.2.

## [0.0.2] - 2026-12-27

### Added
- The timer: a ring that empties as the time goes by, 25 minutes with a 5-minute break, or lengths of your own. Pause, resume and stop.
- A long break after every four sessions, or as many as you like.
- It keeps the right time while the app is closed, when the phone sleeps or restarts, and when its clock is changed.
- A notification that counts down, with Pause and Stop, and one that rings when the time is up, with Start break.
- Tags: Study, Work and Reading, and your own.
- Today's sessions and how long you focused. A session stopped early counts for the time it had.
- docs/FEEL.md: how FocusWright should feel to people coming from Forest and Focus To-Do, written clean-room.

### Permissions
- Notifications, asked on Android 13 and newer with the first session. The timer works without them, but can't ring.
- Exact alarms, never asked, so it rings on the second. Still no internet access.

## [0.0.1] - 2026-12-26

### Added
- App setup: Kotlin and Jetpack Compose, for Android 9 (API 28) and newer.
- Application ID `app.plainwright.focus`.
- Focus screen with an empty state. The timer comes in the next versions.
- About Plainwright screen, from plainwright-common.
- FocusWright app icon, including the themed icon on Android 13 and newer.
- Backup rules: sessions can move to a new phone directly but are never copied to a cloud account.
- Automatic build and tests on GitHub Actions for every push and pull request.

### Permissions
- None. FocusWright does not ask for internet access or anything else.
