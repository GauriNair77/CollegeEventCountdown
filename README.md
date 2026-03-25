# College Event Countdown (Android)
A Jetpack Compose Android app to track upcoming college events with a live animated countdown.
## Features
- Animated next-event countdown card (days, hours, minutes, seconds)
- Event list with time-left indicators
- Add and delete events from the UI
- Foreground service notification that keeps the next countdown visible
- Boot receiver that restores the service after device restart
## Quick Run
```powershell
.\gradlew.bat :app:assembleDebug
```
Install the generated APK from `app\\build\\outputs\\apk\\debug\\app-debug.apk` on an emulator/device.
## Date Input Format
Use this format while adding events:
`YYYY-MM-DD HH:mm`
Example: `2026-12-20 18:30`
