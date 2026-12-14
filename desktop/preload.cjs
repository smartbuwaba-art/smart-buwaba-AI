const { contextBridge, ipcRenderer } = require("electron");

// Expose narrow, named capabilities only. The renderer never receives Node or shell access.
contextBridge.exposeInMainWorld("SmartBuwabaDesktop", Object.freeze({
  platform: process.platform,
  getPlatform: () => process.platform,
  openApp: appName => ipcRenderer.invoke("smart-buwaba:open-app", String(appName || ""))
}));

contextBridge.exposeInMainWorld("ChatBuwabaDesktop", Object.freeze({
  openAssistant: () => ipcRenderer.invoke("chat-buwaba:show-assistant")
}));
