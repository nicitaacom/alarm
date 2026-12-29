# Alarm clock

Kotlin + Jetpack Compose, Android 9 and newer. 3 tabs in the footer: Alarm, Timer, Secundomer. The gear at the top right opens the settings.

## Build and install

```
export JAVA_HOME=~/.jdks/amazon-corretto-17.0.20.10.1-linux-x64
./gradlew :clock:assembleDebug :clock:testDebugUnitTest
adb install -r clock/build/outputs/apk/debug/clock-debug.apk
```

`local.properties` holds `sdk.dir=/usr/lib/android-sdk` and is not in git.

Each push to `production` runs `.github/workflows/apk.yml`: it runs the unit tests, builds the release APK and
publishes it as `alarm.apk` in a new release on GitHub. The release APK is just under 1 MB: R8 drops the code nothing
uses, and the code inside the APK is packed. The debug APK keeps it all and is about 23 MB. It signs with the key in the repository secret `SIGNING_KEYSTORE_BASE64`,
which holds the computer's `~/.config/.android/debug.keystore`, so the APK installs over the one on the phone. Without the secret each
build has its own key, and Android refuses to install it over an installed Alarm.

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
4. `RingActivity` shows the image, the name and the way to stop over the lock screen. It also opens while the clock
   is in front. While another screen is in use, Android shows only the notification, with the image in it
5. Stop ends it, Snooze rings again after the snooze length, and after the silence time without either it is shown
   as missed

While the phone is in use, Android shows a banner in place of the full screen. It has Snooze, and it has Stop only
when the alarm is stopped by Tap. Tapping the banner opens the full screen.

## Stopping an alarm

| Stop by | Stop | Snooze |
| --- | --- | --- |
| Tap | 1 tap on Stop | 1 tap on Snooze |
| Swipe | drag the thumb right | drag the thumb left |
| Type | type the chosen text, then Stop | 1 tap on Snooze |

With Type chosen and no text, it works as Tap. The typing field opens a keyboard that suggests no words, so the
text is typed letter by letter. A timer is always stopped by 1 tap and has no Snooze.

## Settings

| Section | Setting | Default |
| --- | --- | --- |
| Alarms | Stop by | Tap |
| Alarms | Silence after | 1 minute |
| Alarms | Snooze length | 10 minutes |
| Alarms | Gradually increase volume | off |
| Timers | Timer sound: plays for a timer without its own song | the phone's alarm sound |
| Timers | Gradually increase volume | 10 seconds |
| Timers | Vibrate: the starting value of Vibration for a new timer | off |

A timer goes silent after 10 minutes. A gradual ring rises from 30 dB below the chosen volume, see `logic/Ramp.kt`.
Preview always plays at the chosen volume.

## Storage

Everything is in the phone's device protected storage, so an alarm also rings after a reboot, before the 1st unlock.

- the alarms, timers, the stopwatch, saved times and settings: 1 JSON string in the preferences file `clock`
- picked songs and images: copies in `files/media/`, so moving the original changes nothing

## Ring settings

An alarm and a timer use the same settings: Sound on or off, the volume, own song, Vibration on or off.

The volume is in dB below the loudest this phone can ring: 0 dB is the loudest, -60 dB is almost silent, 1 step is 0.5 dB.
A new alarm or timer starts at -40 dB.

Android's own alarm volume is too rough for that: the Shark 9 has 7 steps, and the quietest is only 29.7 dB below the loudest.
So while something rings:

1. `AlarmStream` sets Android's alarm volume to its top step
2. `RingOutput` lowers the song from there to the chosen dB with `MediaPlayer.setVolume`
3. `AlarmStream` puts Android's alarm volume back when the last song ends

An alarm saved with the older percent volume is turned into dB when it is read, by `percentToDb` in `logic/Volume.kt`.

## Buttons

Every button comes from `ui/Buttons.kt`: `PrimaryButton`, `SecondaryButton`, `DangerButton`, `StepButton`. All have a
filled background and the same 12 dp corner. Never use Material's `TextButton`: it has no background, so it reads as a label.
