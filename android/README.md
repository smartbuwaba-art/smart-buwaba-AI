# Chat Buwaba AI — Android app

This is the native Android wrapper for the existing Chat Buwaba AI website.

## Open in Android Studio

1. Open Android Studio.
2. Choose **Open** and select this repository's `android` folder.
3. Let Gradle sync. If Android Studio asks to install Android SDK 35 or a compatible Gradle JDK, accept the recommended installation.
4. Run on a real Android phone or emulator.

The app loads the live Chat Buwaba AI site at `https://smart-buwaba-ai-app.vercel.app/`. It adds an Android JavaScript bridge named `SmartBuwabaNative` so the existing voice-command layer can launch supported installed apps.

## Current native bridge

Supported app IDs include camera, Android Settings, calculator, WhatsApp, YouTube, YouTube Music, Spotify, Facebook, Instagram, Google Maps, Gmail, Chrome, and Play Store. If an app is not installed, selected destinations fall back to their web page.

Microphone access is requested only for the web voice experience. Android displays its normal permission prompt.

## Important limits

- This wrapper does not provide an always-on background wake-word service. Android requires a separately designed foreground microphone service, persistent notification, explicit permission, and battery-aware behavior for that.
- Voice recognition availability depends on the device's speech services and supported languages.
- The app uses the existing secured Vercel API for AI replies; do not put Gemini API keys in Android source code.
