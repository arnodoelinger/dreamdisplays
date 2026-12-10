![Dream Displays 2.0 Banner](https://i.imgur.com/oJPS9DB.png)

<div align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.20.1%20--%201.21+-6c5ce7?style=for-the-badge&logo=minecraft&logoColor=white" alt="Minecraft Version">
  <img src="https://img.shields.io/badge/Release-v2.0.0--rework-00b894?style=for-the-badge" alt="Release Version">
  <img src="https://img.shields.io/badge/Mod%20Loader-Fabric%20%7C%20NeoForge%20%7C%20Paper%20%7C%20Folia-0984e3?style=for-the-badge" alt="Platforms">
</div>

<div align="center">
  <a href="https://github.com/ArtelTroyard/dreamdisplays-2.0"><img src="https://i.imgur.com/fd254hJ.png" height="38" alt="2.0 Fork Repository"></a>
</div>

---

# Dream Displays 2.0 — Unofficial Code Rework & Overhaul

Watch synchronized videos, live streams, and playlists directly on in-game displays with your friends—expanded with per-display queues, multi-screen Sync Groups, granular server permissions, and a server-wide admin control panel.

> **⚠️ Attribution & Fork Notice:**
> **Dream Displays** was originally created and designed by **[@arnodoelinger](https://github.com/arnodoelinger)**.
> Everything in this project—including the core concept, original codebase, branding assets, documentation, and community—belongs to the original creator and contributors. **Only the 2.0 code rework and feature additions listed below were written by [@ArtelTroyard](https://github.com/ArtelTroyard).**
>
> * **Original Repository:** [github.com/arnodoelinger/dreamdisplays](https://github.com/arnodoelinger/dreamdisplays)
> * **Original Modrinth:** [modrinth.com/plugin/dreamdisplays](https://modrinth.com/plugin/dreamdisplays)
> * **Original CurseForge:** [curseforge.com/minecraft/mc-mods/dreamdisplays](https://www.curseforge.com/minecraft/mc-mods/dreamdisplays)
> * **Original Creator's Discord:** [discord.com/invite/uwMMZ2KWk6](https://discord.com/invite/uwMMZ2KWk6) *(Note: This is the original creator's server—please do not report 2.0 fork bugs there)*
> * **Support the Original Creator:** [ko-fi.com/arnodoelinger](https://ko-fi.com/arnodoelinger)

---

## ✨ What's New in the 2.0 Rework?

Building on `arnodoelinger`'s foundation, this rework introduces **16 commits across 58 files (+3,284 / -54 lines)**, focusing on UI modernization, multi-screen synchronization, and server administration:

| Feature | Original Dream Displays (1.x) | Dream Displays 2.0 (Code Rework) |
| :--- | :--- | :--- |
| **User Interface** | Basic single-view display menu | **Overhauled Tabbed Settings UI** with active setting search, live state updates, and hover tooltips. |
| **Media Playback** | Single video URL or search | **Per-Display Media Queue** ("Play Now" vs. "Add to Queue") with persistent "Up Next" lists. |
| **Display Linking** | Standalone screens only | **Sync Groups:** Link physically adjacent displays (`/display link this <other>`) to echo playback and queues. |
| **Server Admin** | Must stand at display to manage | **Server-Wide Admin Control Panel (`/display admin`)**—view, power, loop, and delete all displays server-wide from one screen. |
| **Audio Controls** | Standard volume slider | **Per-Display Audio Range** controls to customize spatial falloff distances. |
| **Access Control** | Open, locked, or region-based | **Server Staff Tier:** Dedicated access level for moderators alongside owner and region permissions. |
| **Power & Loop** | Basic playback controls | **Powered On/Off Switch** (`/display power <on/off>`), Loop toggle (off by default), and automatic live-stream loop locks. |

---

## 📺 Supported Sources

Inherited from the original Dream Displays media engine, supporting ad-free video and live broadcasts directly on Minecraft blocks:

| Source | Support Details |
| :---: | :--- |
| <img src="https://cdn.simpleicons.org/youtube" width="22" height="22"> **YouTube** | Videos and livestreams (ad-free, multi-audio language support, up to 4K). |
| <img src="https://cdn.simpleicons.org/twitch" width="22" height="22"> **Twitch** | Live channels, VODs, and clips. |
| <img src="https://cdn.simpleicons.org/kick" width="22" height="22"> **Kick** | Live channels and VODs. |
| <img src="https://cdn.simpleicons.org/bilibili" width="22" height="22"> **Bilibili** | Videos, live channels, and bangumi. |
| <img src="https://cdn.simpleicons.org/vimeo" width="22" height="22"> **Vimeo** | Public videos and live events. |
| <img src="https://cdn.simpleicons.org/ffmpeg" width="22" height="22"> **Direct Links** | Direct video files and live streams. |
| <img src="https://cdn.simpleicons.org/googledrive" width="22" height="22"> **Share Links** | Google Drive, Dropbox, and Imgur direct links. |

---

## 🚀 Key Additions in the 2.0 Code Rework

### 1. Per-Display Media Queues & Smart Picker
* **"Up Next" List:** Queue up multiple videos, streams, or links directly inside a display's settings.
* **Play Now / Add to Queue Picker:** Pasting a link lets you immediately swap what is playing or queue it up next without interrupting the current video.
* **Smart Loop & Live Locks:** Loop defaults to **Off** (stopping cleanly at the last frame) and automatically locks when a live stream is playing.

### 2. Sync Groups (Multi-Screen Linking)
* Stand at one display and run `/display link this <other>` to pair two physically adjacent screens (touching or separated by a single wall block).
* Play, pause, seek, video changes, and queues echo across both displays automatically while keeping each display's individual audio range, loop state, and access rules intact.

### 3. Server-Wide Admin Control Panel (`/display admin`)
* Opens a centralized dashboard showing every display across the entire server at a glance.
* Operators can remotely power displays on/off, toggle looping, audit linked Sync Groups, delete individual displays, or mass-enable/disable displays without walking up to them in-game.

### 4. Redesigned Settings Menu & Permissions
* **Tabbed Layout & Working Search:** Quickly filter settings with the live search bar and inspect what each option does via hover hints.
* **Server Staff Access Tier:** Lock displays to staff members without stripping owner configuration rights.
* **Per-Display Audio Range:** Control exactly how far a display's audio travels in-world.

---

## 🛠️ Command Reference

### Player Commands
* `/display create <width> <height>` — Create a new display.
* `/display link this <other>` — Link two adjacent displays into a **Sync Group**.
* `/display power <on/off>` — Toggle the active power state of a display.
* `/display info` — View display details, queue, and sync status.

### Admin Commands
* `/display admin` — Open the **Server-Wide Admin Control Panel**.
* `/display reload` — Reload configuration and displays.
* `/display delete <id>` — Permanently remove a display.

---

## 📦 Installation & Original Documentation

1. **Download:** Grab the 2.0 rework build from the [Releases](https://github.com/ArtelTroyard/dreamdisplays-2.0/releases) tab of this repository.
2. **Setup:** Drop the `.jar` into your `mods` or `plugins` folder (supports Fabric, NeoForge, Paper, and Folia).
3. **Original Guides & Wiki:** For general setup instructions and original documentation, refer to `arnodoelinger`'s official wiki:
   * [Original Installation Guide](https://github.com/arnodoelinger/dreamdisplays/wiki/%C2%A71.-Installation)
   * [Original Usage Guide](https://github.com/arnodoelinger/dreamdisplays/wiki/%C2%A72.-Using-displays)
   * [Full Original Wiki](https://github.com/arnodoelinger/dreamdisplays/wiki)

---

## ❤️ Full Credits

* **Original Mod, Concept, Base Code & Branding:** [@arnodoelinger](https://github.com/arnodoelinger) ([Original Dream Displays](https://github.com/arnodoelinger/dreamdisplays))
* **Original Renders & Visual Assets:** [@WHYSUMI](https://namemc.com/profile/WHYSUMI.1)
* **2.0 Code Rework & Feature Overhaul:** [@ArtelTroyard](https://github.com/ArtelTroyard)
