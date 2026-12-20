# SmartCast / ChatGPTCast

Dual-app Android casting prototype for a TV receiver and Android phone sender.

## Modules
- `tv-receiver`: Android TV receiver, TCP stream listener and H.264 surface playback.
- `mobile-caster`: Android sender using MediaProjection and H.264 hardware encoding.
- `docs/`: architecture, limitations and device testing notes.

## Current implementation status
This repository is the first runnable prototype, not a production-ready Miracast/DLNA implementation.
- Phone screen capture uses Android MediaProjection (user consent is required).
- Video is encoded as H.264 and sent over the local network to the TV receiver.
- TV receives and decodes H.264 with MediaCodec.
- Android playback-audio capture is permission/API/policy dependent and is not yet wired into the stream.
- DLNA (UPnP MediaRenderer) and native Miracast Sink integration are planned modules, not implemented yet.
- Protected/secure windows and DRM content may appear black; applications can prohibit playback capture.

## Build
Open this repository in Android Studio (Giraffe or newer), install Android SDK 35, then build:
```bash
./gradlew assembleDebug
```
The CI workflow also builds both debug APKs.

## Network
Both devices must be on the same LAN and client isolation must be disabled. The TV receiver listens on TCP port **37655**. Enter the TV's LAN IPv4 address in the phone app.

## Device compatibility
The TV app requires Android 7.0/API 24 or newer. The sender requires Android 10/API 29 or newer for the intended capture workflow. Actual Vidda model compatibility, hardware decoder behavior and background restrictions must be tested on-device.

## Security
The prototype uses an unencrypted LAN TCP connection and has no pairing/authentication. Use only on a trusted home network. Do not expose port 37655 to the internet.
