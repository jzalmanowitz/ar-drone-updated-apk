# AR.FreeFlight for current Android phones

Parrot's AR.FreeFlight 2.4.15 for the AR.Drone 1 and 2, made to run on Android 7.0 and later, including phones that
no longer run 32-bit apps. It needs no Parrot server or account.

The original app stopped working because everything that talked to the drone was 32-bit native code built in a way
current Android refuses to load. Here that part is a new implementation in plain Java. The screens and flight controls
are the original ones, recovered from the APK.

## Install

1. Copy `release/AR.FreeFlight-3.0.3.apk` to the phone and open it. Android asks once for permission to install from that source.
2. Google Play Protect may warn that it does not know the developer. That is expected for an app outside the store.

The app installs next to the original (`org.freeflight.revived`) and does not replace it.

## Fly

1. Put the battery in and wait for the drone's wifi network, `ardrone_…` or `ardrone2_…`.
2. Join it in the phone's wifi settings. Android will say the network has no internet: **choose to stay connected**.
3. Recommended: turn mobile data off while flying. The app uses only wifi for the drone, so it does not strictly need
   this, but some phones leave a wifi network without internet by themselves when they have mobile data (Samsung:
   "Switch to mobile data" in the wifi settings), and that cuts the connection to the drone in flight.
4. Open the app. "Piloting" becomes available once the drone answers.

For the first flight, read the checks below first.

### First-flight checks

The app was tested in Android 14 and Android 17 emulators against simulated drones. With a real AR.Drone 2 and a real
Android 17 phone, the connection, the live picture, and take-off, landing and emergency stop on the floor work; nobody
has flown with it yet. Before the first flight:

1. With the drone on the floor, open the flight screen and check that the picture and the battery level appear.
2. Press Emergency. The four lights on the drone should turn red. Press Take off once to clear it; the drone does not
   take off until you press it again.
3. Take off outdoors or in a large room, about 1 m up, and try each direction gently. Land.
4. While hovering low, leave the app with the home button. The drone should hover, then land after about 5 seconds.

If the drone was ever paired with another phone, it ignores this one. Hold the reset button under the drone for about
5 seconds (AR.Drone 2: beside the battery connector) to remove the pairing.

### Flight log

The app notes the battery level, warnings, take-offs, landings and emergency stops with their times. The log stays on
the phone, in `Android/data/org.freeflight.revived/files/flightlog.txt`. To read it from a computer:

    adb shell cat /sdcard/Android/data/org.freeflight.revived/files/flightlog.txt

## Differences from the original

Safety:

- Leaving the flight screen makes the drone hover at once and land after about 5 seconds.
- A touch that the system interrupts (a call, a gesture) now releases the stick. The original could leave it pressed.
- Holding the phone level in tilt mode always means "hover". The original kept sending the last small tilt.
- After an emergency stop, the first press of Take off only clears the emergency.

No longer included:

- Firmware updates, AR.Drone Academy, games, shop and the information pages: the servers are gone.
- Recording to a USB stick in the drone. Videos and photos are saved on the phone, in `DCIM/AR.Drone`.
- Pairing the drone with the phone. Android no longer tells apps the phone's real wifi address, so pairing would lock
  the phone out. Removing an existing pairing works.
- GPS positions in photos and videos.

## Build

JDK 17 or later, Gradle 8.9 or later and the Android SDK (platform 35) are needed.

    export ANDROID_HOME=/path/to/android-sdk
    gradle :link:test :app:lintDebug :app:assembleRelease

The APK is written to `app/build/outputs/apk/release/`. It is signed with `app/sideload.keystore`, which is in the
repository on purpose so that every build can update an installed one. Anyone can sign with that key, so install only
APKs you built yourself or got from someone you trust.

- `link/`: the drone protocol in plain Java, with a simulated drone for the tests
- `app/`: the Android app

To try the app without a drone, start the simulator and run the app in the Android emulator. The emulator must use
other ports than the drone, for example `emulator -port 5580`:

    gradle :link:testClasses
    java -cp link/build/classes/java/main:link/build/classes/java/test:link/build/resources/test \
        org.freeflight.link.FakeDrone 2.4.8 video.pave

## Rights

AR.Drone, AR.FreeFlight, and the original app's code and artwork belong to Parrot. This is an unofficial project for
keeping existing drones usable and is not connected with Parrot.

The pixel letters on the start screen use the font VT323, copyright 2011 The VT323 Project Authors, under the SIL Open
Font License (`app/src/main/assets/fonts/vt323-OFL.txt`).
