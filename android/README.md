# Chat Buwaba AI — Android app

This is the native Android wrapper for the Smart Buwaba AI website.

## Build without Android Studio

GitHub Actions builds a debug APK in the cloud whenever files in `android/`, `index.html`, or `jarvis.html` change.

1. Open the repository's **Actions** tab.
2. Choose **Build Smart Buwaba Android APK**.
3. Open the latest successful run.
4. Download the `smart-buwaba-android-debug-apk` artifact and extract `app-debug.apk`.
5. Transfer the APK to the phone and install it. Android may ask you to approve installation from that file source.

## Android app controls

The JavaScript bridge is named `SmartBuwabaNative`. It supports launching installed apps and system screens: Camera, Settings, Wi-Fi, Bluetooth, Calculator, Files, WhatsApp, YouTube, YouTube Music, Spotify, Facebook, Instagram, Google Maps, Gmail, Chrome, Play Store, Phone dialer, Messages, Contacts, Calendar, and Clock/alarms.

JARVIS shows a confirmation before each app launch. Phone opens the dial screen only; Messages opens a draft screen only. The app does not silently place calls or send messages. Android itself remains in control of any permissions and final actions.

Microphone permission is requested only when the voice feature asks for it. No camera permission is requested by the camera-free JARVIS desktop studio.

## Owner access

JARVIS Admin Space and native app voice commands require the verified Firebase owner account smartbuwaba@gmail.com. Sign in on the main Chat Buwaba page, verify the email, then open JARVIS to register the local voice profile and PIN.

## Security and limitations

- The native bridge is available only inside the trusted Smart Buwaba WebView.
- Only allow-listed app identifiers can be launched.
- App availability depends on the Android version and which apps are installed.
- This wrapper does not provide an always-on background wake-word service.
- AI replies use the existing secured Vercel API. Never put Gemini API keys in Android source code.
