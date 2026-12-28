# Alarm clock

Kotlin + Jetpack Compose, Android 9 and newer. 3 tabs in the footer: Alarm, Timer, Secundomer.

## Build and install

```
export JAVA_HOME=~/.jdks/amazon-corretto-17.0.20.10.1-linux-x64
./gradlew :clock:assembleDebug :clock:testDebugUnitTest
adb install -r clock/build/outputs/apk/debug/clock-debug.apk
```

`local.properties` holds `sdk.dir=/usr/lib/android-sdk` and is not in git.

## Folders

All under `clock/src/main/java/com/nicitaacom/alarm/`

| Folder | What it holds |
| --- | --- |
| `data/` | the saved alarms, timers and times, and the copies of picked songs and images |
| `logic/` | the next ring time, the dB volume and the texts, covered by unit tests |
| `ring/` | scheduling, the ringing service, sound, vibration, notifications |
| `ui/` | the 3 tabs, the alarm editor and the ringing screen |

## How an alarm rings

1. `Scheduler.schedule` hands the time to Android with `AlarmManager.setAlarmClock`
2. At that time `AlarmReceiver` starts `RingService`
3. `RingService` moves the alarm on (next weekday, or off), then plays the song and vibrates
4. `RingActivity` shows the image, the name, Snooze and Stop over the lock screen
5. Stop ends it, Snooze rings again in 5 minutes, and after 10 minutes without either it is shown as missed

While the phone is in use, Android shows a banner with Snooze and Stop in place of the full screen.

## Storage

Everything is in the phone's device protected storage, so an alarm also rings after a reboot, before the 1st unlock.

- the alarms, timers, the stopwatch and saved times: 1 JSON string in the preferences file `clock`
- picked songs and images: copies in `files/media/`, so moving the original changes nothing

## Ring settings

An alarm and a timer use the same settings: Sound on or off, the volume, own song, Vibration on or off.

The volume is in dB below the loudest this phone can ring: 0 dB is the loudest, -60 dB is almost silent, 1 step is 0.5 dB.

Android's own alarm volume is too rough for that: the Shark 9 has 7 steps, and the quietest is only 29.7 dB below the loudest.
So while something rings:

1. `AlarmStream` sets Android's alarm volume to its top step
2. `RingOutput` lowers the song from there to the chosen dB with `MediaPlayer.setVolume`
3. `AlarmStream` puts Android's alarm volume back when the last song ends

An alarm saved with the older percent volume is turned into dB when it is read, by `percentToDb` in `logic/Volume.kt`.

## Buttons

Every button comes from `ui/Buttons.kt`: `PrimaryButton`, `SecondaryButton`, `DangerButton`, `StepButton`. All have a
filled background and the same 12 dp corner. Never use Material's `TextButton`: it has no background, so it reads as a label.
