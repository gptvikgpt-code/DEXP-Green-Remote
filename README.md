# DEXP Green Remote

Android remote-control project for DEXP U43H8000E.

## Build
GitHub Actions builds a debug APK on every push to `main` and on manual workflow dispatch. Open the **Actions** tab and download the artifact named **DEXP-Green-Remote-debug-apk**.

## Current implementation
- Full-screen green remote layout based on the key arrangement shown in the DEXP U43H8000E manual.
- Detects whether Android exposes a Consumer IR transmitter.
- Voice recognition captures speech locally through Android's speech-recognition activity.

## Important hardware/protocol limitation
The exact IR carrier/protocol/key codes for this TV have not yet been verified, so the buttons intentionally do not transmit guessed codes. Voice recognition currently transcribes a phrase; it does not yet send that phrase to the TV. Network and Bluetooth control require confirming the TV's supported remote protocol and pairing/API behavior.

The DEXP U43H8000E manual documents a remote with power, mute, navigation/OK, back, settings, TV, home, voice, source, play/pause and volume controls. It does not publish raw IR timings or Bluetooth HID implementation details.
