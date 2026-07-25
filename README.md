# SignalSafe Android MVP

This is a no-account Android implementation with no cloud backend, paid APIs, trackers, or subscriptions.

## Real features included

- On-device emergency guides.
- Real GPS coordinate lookup and local saving of the last safe location.
- One-tap opening of the saved location in a map app. Download the city in Google Maps before an outage for map rendering and driving navigation.
- Real Bluetooth Low Energy peer discovery plus a small serverless, foreground BLE broadcast mesh. Two nearby Android phones running SignalSafe can exchange short public check-ins and relay them up to two hops.
- Explicit, user-confirmed SMS draft containing the saved location—no background sending.
- **Watch mode**: a user-started foreground service with a persistent notification that listens for nearby mesh messages while the screen is locked and alerts on receipt. It consumes battery and can be stopped from the app or notification.
- A Meshtastic setup handoff, because actual long-range relay requires compatible LoRa hardware.

## Honest limitations

This source does **not** yet offer an offline rendered map, encrypted messaging/storage, a local language model, or a native Meshtastic protocol client. The included Bluetooth mesh is intentionally a small public prototype—not a replacement for a tested emergency system. Each missing item needs a dedicated, field-tested module; falsely representing these safety features as live would be risky.

### Offline AI boundary

An offline assistant cannot be added by calling an online API. It needs a downloaded, local GGUF model and a native inference engine such as llama.cpp. See [MODEL_SETUP.md](MODEL_SETUP.md) for the exact model and the remaining Android build work. Until that runtime is compiled and tested, the Guide remains an intentionally limited, verified offline library.

## Build

Open this folder in Android Studio. It needs Android SDK 35 and the Android Gradle Plugin will be resolved by Android Studio/Gradle on the first build. No paid account is needed. Test the location and Bluetooth paths on a real Android device.

The app deliberately asks for permissions at the moment a feature is used. It never sends messages or location data without switching to Android's visible SMS composer.

## What you need to do manually

1. Install Android Studio and its Android SDK 35, if they are not already installed.
2. Open this `signalsafe-android` folder in Android Studio and choose **Run** with a USB-connected Android phone (not an emulator).
3. On two test phones, allow Bluetooth permissions, open **Connect**, press **Start nearby mesh**, then send a check-in of 12 characters or fewer. Keep both apps in the foreground while testing.
4. For GPS, test outdoors. For the SMS fallback, add the recipient in the Android SMS app before sending—the app never picks or sends to a contact by itself.
5. To test **Watch mode**, open Connect, tap **Turn on Watch mode**, allow notifications, lock the phone, then send a mesh message from the other test phone. SignalSafe should show a message notification. Stop Watch mode when you are done; it draws battery while listening.

Do not use this prototype as your sole emergency plan. Test it locally first and retain official emergency-contact methods.
