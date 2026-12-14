# Smart Buwaba AI

Smart Buwaba AI is a multilingual assistant with a camera-free JARVIS holographic workspace, browser voice tools, image generation, and optional Android/Windows companion apps.

## Main links
- Web app: https://smart-buwaba-ai-app.vercel.app/
- JARVIS workspace: https://smart-buwaba-ai-app.vercel.app/jarvis.html
- Repository: https://github.com/smartbuwaba-art/smart-buwaba-AI

## Owner access
JARVIS Admin Space and native app voice commands are reserved for the verified Firebase account smartbuwaba@gmail.com. Create or sign in to that account on the main app, verify the email using the message Firebase sends, then open JARVIS and register the voice profile and 6-digit PIN on that device.
Voice similarity and the local PIN are extra client-side checks, not high-security biometric authentication. Do not reuse an important password or PIN here. Visitor activity notes are stored locally in the browser/device only; they are not remotely delivered to the owner.

## Android
The Android wrapper is built in GitHub Actions. Open the latest successful Build Smart Buwaba Android APK run and download the smart-buwaba-android-debug-apk artifact. The debug APK is for testing, not a Play Store release.

## Windows
The Windows portable companion is built in GitHub Actions. Open the latest successful Build Smart Buwaba Windows Companion run and download the smart-buwaba-windows-portable artifact.

## Configuration
The server requires GEMINI_API_KEY in the hosting provider's environment variables. Optional Google Cloud Nyanja transcription requires GOOGLE_CLOUD_SPEECH_API_KEY and GOOGLE_CLOUD_PROJECT_ID. Never put server API keys in browser code or commit them to this repository.

## Verification notes
GitHub Actions builds confirm that the source compiles/package steps complete. They do not prove that every device, microphone, Firebase account, or hosted API integration has been physically tested. Check the deployment provider's latest deployment and function logs after each release.