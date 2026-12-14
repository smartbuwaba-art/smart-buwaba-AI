const { app, BrowserWindow, ipcMain, shell, session, Tray, Menu, nativeImage, screen } = require("electron");
const { spawn } = require("node:child_process");
const path = require("node:path");
const { pathToFileURL } = require("node:url");

const APP_URL = "https://smart-buwaba-ai-app.vercel.app/";
const APP_ORIGIN = new URL(APP_URL).origin;
const INTERNAL_HOSTS = new Set(["smart-buwaba-ai-app.vercel.app", "accounts.google.com", "myaccount.google.com"]);
const EXTERNAL_URLS = Object.freeze({
  youtube_music: "https://music.youtube.com/",
  youtube: "https://www.youtube.com/",
  spotify: "https://open.spotify.com/",
  whatsapp: "https://web.whatsapp.com/",
  facebook: "https://www.facebook.com/",
  instagram: "https://www.instagram.com/",
  google_maps: "https://maps.google.com/",
  gmail: "https://mail.google.com/",
  chrome: "https://www.google.com/",
  browser: "https://www.google.com/",
  play_store: "https://play.google.com/store",
  chatgpt: "https://chatgpt.com/"
});
const WINDOWS_COMMANDS = Object.freeze({
  calculator: ["calc.exe", []],
  notepad: ["notepad.exe", []],
  file_explorer: ["explorer.exe", []],
  files: ["explorer.exe", []],
  task_manager: ["taskmgr.exe", []],
  paint: ["mspaint.exe", []]
});

let assistantWindow = null;
let bubbleWindow = null;
let tray = null;

const iconSvg = '<svg xmlns="http://www.w3.org/2000/svg" width="64" height="64" viewBox="0 0 64 64"><defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop stop-color="#8df7c2"/><stop offset="1" stop-color="#80e8ff"/></linearGradient></defs><circle cx="32" cy="32" r="30" fill="url(#g)"/><text x="32" y="43" font-family="Arial,sans-serif" font-size="36" font-weight="900" text-anchor="middle" fill="#08131c">B</text></svg>';
const appIcon = nativeImage.createFromDataURL("data:image/svg+xml;base64," + Buffer.from(iconSvg).toString("base64"));

function isTrustedUrl(rawUrl) {
  try {
    const url = new URL(rawUrl);
    return url.protocol === "https:" && INTERNAL_HOSTS.has(url.hostname);
  } catch {
    return false;
  }
}

function isAllowedInternalUrl(rawUrl) {
  try {
    const url = new URL(rawUrl);
    return url.protocol === "https:" &&
      (INTERNAL_HOSTS.has(url.hostname) || url.hostname.endsWith(".firebaseapp.com"));
  } catch {
    return false;
  }
}

function isApprovedExternalUrl(rawUrl) {
  try {
    const url = new URL(rawUrl);
    if (url.protocol !== "https:") return false;
    return Object.values(EXTERNAL_URLS).some(value => {
      const host = new URL(value).hostname;
      return url.hostname === host || url.hostname.endsWith("." + host);
    });
  } catch {
    return false;
  }
}

function launchWindowsCommand(command, args) {
  if (process.platform !== "win32") return Promise.resolve(false);
  return new Promise(resolve => {
    try {
      const child = spawn(command, args, { detached: true, windowsHide: true, stdio: "ignore", shell: false });
      child.once("spawn", () => { child.unref(); resolve(true); });
      child.once("error", () => resolve(false));
    } catch {
      resolve(false);
    }
  });
}

async function openApprovedApp(appName) {
  if (typeof appName !== "string") return false;
  const key = appName.trim().toLowerCase();
  if (Object.hasOwn(WINDOWS_COMMANDS, key)) {
    const [command, args] = WINDOWS_COMMANDS[key];
    return launchWindowsCommand(command, args);
  }
  if (key === "settings" || key === "camera" || key === "clock") {
    if (process.platform !== "win32") return false;
    const target = { settings: "ms-settings:", camera: "microsoft.windows.camera:", clock: "ms-clock:" }[key];
    try { await shell.openExternal(target); return true; } catch { return false; }
  }
  if (Object.hasOwn(EXTERNAL_URLS, key)) {
    try { await shell.openExternal(EXTERNAL_URLS[key]); return true; } catch { return false; }
  }
  return false;
}

function openAssistant() {
  if (assistantWindow && !assistantWindow.isDestroyed()) {
    if (assistantWindow.isMinimized()) assistantWindow.restore();
    assistantWindow.show();
    assistantWindow.focus();
    return;
  }
  assistantWindow = createAssistantWindow();
  assistantWindow.on("closed", () => { assistantWindow = null; });
}

function createAssistantWindow() {
  const win = new BrowserWindow({
    width: 1180,
    height: 780,
    minWidth: 760,
    minHeight: 560,
    title: "Smart Buwaba AI",
    icon: appIcon,
    backgroundColor: "#03070b",
    webPreferences: {
      preload: path.join(__dirname, "preload.cjs"),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true,
      webSecurity: true
    }
  });

  win.webContents.setWindowOpenHandler(({ url }) => {
    if (isAllowedInternalUrl(url)) return { action: "allow" };
    if (isApprovedExternalUrl(url)) void shell.openExternal(url).catch(() => {});
    return { action: "deny" };
  });

  win.webContents.on("will-navigate", (event, targetUrl) => {
    if (isAllowedInternalUrl(targetUrl)) return;
    event.preventDefault();
    if (isApprovedExternalUrl(targetUrl)) void shell.openExternal(targetUrl).catch(() => {});
  });

  win.loadURL(APP_URL);
  return win;
}

function createBubbleWindow() {
  const area = screen.getPrimaryDisplay().workArea;
  const win = new BrowserWindow({
    width: 76,
    height: 76,
    x: Math.max(area.x, area.x + area.width - 94),
    y: Math.max(area.y, area.y + area.height - 100),
    frame: false,
    transparent: true,
    resizable: false,
    movable: true,
    alwaysOnTop: true,
    skipTaskbar: true,
    hasShadow: false,
    show: false,
    webPreferences: {
      preload: path.join(__dirname, "preload.cjs"),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true,
      webSecurity: true
    }
  });
  win.loadFile(path.join(__dirname, "bubble.html"));
  win.once("ready-to-show", () => win.show());
  win.on("closed", () => { bubbleWindow = null; });
  return win;
}

function createTray() {
  if (tray) return;
  tray = new Tray(appIcon);
  tray.setToolTip("Smart Buwaba AI");
  tray.setContextMenu(Menu.buildFromTemplate([
    { label: "Open Smart Buwaba", click: openAssistant },
    { label: "Show floating B", click: () => { if (!bubbleWindow) bubbleWindow = createBubbleWindow(); else bubbleWindow.show(); } },
    { label: "Hide floating B", click: () => bubbleWindow?.hide() },
    { type: "separator" },
    { label: "Quit", click: () => app.quit() }
  ]));
  tray.on("double-click", openAssistant);
}

app.whenReady().then(() => {
  app.setAppUserModelId("com.smartbuwaba.desktop");

  session.defaultSession.setPermissionRequestHandler((webContents, permission, callback, details) => {
    const requestingUrl = details?.requestingUrl || webContents?.getURL() || "";
    const audioOnly = permission === "media" &&
      Array.isArray(details?.mediaTypes) &&
      details.mediaTypes.length === 1 &&
      details.mediaTypes[0] === "audio";
    callback(isTrustedUrl(requestingUrl) && audioOnly);
  });
  session.defaultSession.setPermissionCheckHandler((webContents, permission, requestingOrigin) => {
    return permission === "media" && requestingOrigin === APP_ORIGIN;
  });

  ipcMain.handle("smart-buwaba:open-app", async (event, appName) => {
    if (!isTrustedUrl(event.senderFrame?.url || event.sender.getURL())) return false;
    return openApprovedApp(appName);
  });
  ipcMain.handle("chat-buwaba:show-assistant", event => {
    const expectedBubbleUrl = pathToFileURL(path.join(__dirname, "bubble.html")).href;
    if (event.senderFrame?.url !== expectedBubbleUrl) return false;
    openAssistant();
    return true;
  });

  openAssistant();
  bubbleWindow = createBubbleWindow();
  createTray();
  app.on("activate", () => openAssistant());
});

