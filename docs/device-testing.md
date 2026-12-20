# Vidda / iQOO test checklist

1. Record TV exact model, Android version, SoC and firmware build.
2. Install `tv-receiver-debug.apk` and confirm TCP 37655 is reachable from the phone.
3. Install `mobile-caster-debug.apk` on an Android 10+ phone.
4. Connect both devices to the same Wi-Fi; disable AP/client isolation.
5. Start receiver, enter its LAN IPv4 address on phone, grant MediaProjection permission.
6. Test home screen first, then ordinary video, then Red Fruit (Hongguo) app.
7. Check decoder support, portrait/landscape rotation, audio capture restrictions, protected-window behavior, latency and thermal throttling.
8. Capture logcat if playback fails: `adb logcat | grep -iE 'MediaCodec|MediaProjection|SmartCast'`.

Do not assume Red Fruit audio or DRM-protected frames are capturable. Android apps can opt out of playback capture and secure screen capture.
