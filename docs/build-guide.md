# Build guide

## Local build
1. Install Android Studio and JDK 17.
2. Install Android SDK Platform 35 and the matching Build Tools from SDK Manager.
3. Open the repository root in Android Studio, allow Gradle sync, then run the `assembleDebug` Gradle task.
4. APK outputs:
   - `tv-receiver/build/outputs/apk/debug/tv-receiver-debug.apk`
   - `mobile-caster/build/outputs/apk/debug/mobile-caster-debug.apk`

The GitHub Actions workflow builds both modules and uploads the APKs as the `smartcast-debug-apks` artifact when the build succeeds.

## Install
Enable installation from the chosen file manager/browser as needed, then install the TV receiver on the TV and sender on the phone. The TV and phone must share a LAN.

## Troubleshooting
- If Gradle sync fails, verify JDK 17 is selected in Android Studio.
- If the TV app cannot receive a connection, check Wi-Fi client isolation and the TV firewall.
- If the decoder reports format errors, the prototype's codec-config handling may need device-specific work; capture logcat and attach it to an issue.
