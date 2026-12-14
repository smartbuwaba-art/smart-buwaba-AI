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
