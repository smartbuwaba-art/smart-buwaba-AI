# Smart Buwaba AI — Windows companion

The Windows companion packages the Smart Buwaba website in a desktop window and adds a draggable floating **B** shortcut plus a system-tray menu.

## Build

GitHub Actions builds the portable Windows executable whenever files in `desktop/`, `index.html`, or `jarvis.html` change.

1. Open the repository's **Actions** tab.
2. Choose **Build Smart Buwaba Windows Companion**.
3. Open the latest successful run.
4. Download the `smart-buwaba-windows-portable` artifact.

To build locally on Windows:

```powershell
npm install
npm run dist:win
```

## JARVIS desktop controls

The native bridge can open Calculator, Notepad, File Explorer, Task Manager, Paint, Windows Settings, and Camera. It can also open approved web apps such as WhatsApp Web, YouTube, Spotify, Facebook, Instagram, Google Maps, and Gmail.

JARVIS asks before each app launch. The browser version alone cannot launch local Windows programs; use the packaged companion for that capability.

Voice mode is user-started. The floating shortcut does not listen to the microphone in the background.

## Owner access

JARVIS Admin Space and app-launch voice commands require the verified Firebase owner account smartbuwaba@gmail.com. Sign in on the main Chat Buwaba page and verify the email before setting up the local voice profile and PIN.

## Voice profile and performance

The JARVIS voice page can optionally register three short microphone samples and compare later samples locally on the device. Only a small numeric feature profile is stored in browser storage; raw microphone recordings are not saved. This is an experimental voice similarity feature, not biometric authentication and not a substitute for Windows sign-in or approval prompts.

JARVIS also selects Lite, Balanced, or Enhanced visual mode using browser-reported device memory and CPU thread hints. Low-memory devices reduce interface animations. Browser memory reports are estimates and may not be available on every device.
