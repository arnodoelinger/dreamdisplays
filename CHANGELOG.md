# 1.10.13 Release

## Highlights

- Stable Minecraft 26.4 support; added support for 26.4.1
- Improved Google Drive playback
- Fixed crashes on newer `NeoForge` betas
- Minor fixes and improvements

## Client

### Features

- Stable Minecraft 26.4 support
- Added Minecraft 26.4.1 support
- Full `Iris` and `Cloth Config` compatibility on 26.4
- Removed the native libraries for Intel Macs

### Improvements

- More reliable Google Drive video playback and clearer warnings when a link can't be played
- `Iris` integration on 26.4 now calls the `Iris` API directly
- Updated `Gradle` dependency to 9.9.4

### Fixes

- Fixed the crash on `NeoForge` 26.4.0.6-beta and newer ([#302](https://github.com/arnodoelinger/dreamdisplays/issues/302))
- Fixed Google Drive hardware acceleration issues
- Fixed the config screen being unavailable with an outdated `Cloth Config` on 26.4

## Server

### Features

- Stable Minecraft 26.4 support
- Added Minecraft 26.4.1 support

# 1.10.12 Release

## Highlights

- Added experimental support for Minecraft 26.4
- New rendering system: it's faster, more stable, and supports more shader packs
- Displays near the edge of the display distance stay silent
- Fixed minor audio and packet issues
- Fixed Google Drive issues
- Codebase improvements

## Client

### Features

- Added experimental support for Minecraft 26.4
- Displays hidden behind terrain are no longer drawn, which saves performance with many displays around
- GPU video conversion now also works on Minecraft 26.3 and with `Iris` / `Oculus` shader packs
- Displays near the edge of the display distance are now silent and fade in as you get closer, so you no longer hear every display around you at once

### Improvements

- New rendering system
- Direct support for `Iris`, `Oculus`, `Sodium`, `Embeddium` and `Rubidium`
- `NeoForge` 26.3 now runs on the stable `NeoForge` release
- Google Drive now shows a clear error when it refuses to serve a file
- Codebase improvements

### Fixes

- Fixed no audio on some Linux setups where `Java` picked the wrong output device ([#130](https://github.com/arnodoelinger/dreamdisplays/issues/130))
- Fixed 3D audio coming from the opposite side on 1.20.1 and below ([#289](https://github.com/arnodoelinger/dreamdisplays/issues/289))
- Fixed Google Drive videos buffering, freezing or stopping after a minute, especially large files ([#290](https://github.com/arnodoelinger/dreamdisplays/issues/290))
- Fixed Google Drive videos showing 0:00 as their length and not being seekable
- The mod now retries its handshake if the server misses it, so it is detected reliably ([#294](https://github.com/arnodoelinger/dreamdisplays/issues/294))
- Switched on stable `FFmpeg` 9.1 release ([#292](https://github.com/arnodoelinger/dreamdisplays/issues/292))

## Server

### Features

- Added experimental support for Minecraft 26.4

### Improvements

- Codebase improvements

### Fixes

- Fixed players with the mod sometimes being told to install it ([#294](https://github.com/arnodoelinger/dreamdisplays/issues/294))

# 1.10.11 Release

## Highlights

- Fixed the "FFmpeg binary not available" error on fresh installs
- `Bilibili` videos now more stable
- API: improvements to display transforms and display boxes
- Minor improvements and fixes

## Client

### Features

- API: added `DreamDisplays.transforms`: an addon says where a display really is
- API: added `DisplayBox` (the blocks of a display) and `DisplayTransform`
- API: added `Display.box`, `Display.transform`, `Display.pose` and `Display.distanceTo(...)`
- API: `DreamDisplays.placements`, `PlacementTransform` and `DisplayGeometry` are deprecated in favor of
  `DreamDisplays.transforms`, `DisplayTransform` and `DisplayBox`

### Improvements

- `Apple Silicon` Macs now get an `FFmpeg` build with HTTPS support
- Better error message when `Windows Smart App Control` blocks `FFmpeg`
- Downloaded `FFmpeg` and `Deno` builds are now verified before use
- Browser cookies (when enabled) are now only used for `YouTube`
- API: `DreamDisplays.displays.near(...)` now measures to a display's nearest block where it really is

### Fixes

- Fixed the "FFmpeg binary not available" error on fresh installs
- Fixed `Bilibili` videos failing to play when resolved to unstable nodes
- Fixed the in-process `FFmpeg` libraries failing to download on `Windows` and `Linux`
- Fixed clicks missing displays that an addon has moved

## Server

### Features

- API: added `DreamDisplaysServer.transforms`: displays an addon has moved are sent to the players near where they
  really are
- API: added `ServerDisplay.box`, `transform`, `pose`, `distanceTo(...)` and `moveTo(world, box)`, and
  `ServerDisplays.create(owner, world, box)`
- API: added `DisplayVeto.Cleanup`: plugins can keep a display that would be removed because its blocks are gone
- API: `ServerDisplay.moveTo(...)`, `ServerDisplays.create(...)`, and `ServerDisplay.x`, `y` and `z`, are deprecated
  in favor of the `DisplayBox`

### Improvements

- API: `DreamDisplaysServer.displays.near(...)` now measures to a display's nearest block where it really is,
  not to its center
- Reports now require being near the display and are rate-limited per player
- Outdated-client notices are rate-limited, so a client can no longer flood the server log
- Malformed packets from a client no longer flood the server log

### Fixes

- Fixed how the proxy plugin handles plugin messages on `Velocity` and `BungeeCord` networks
- Fixed reports failing to send for displays with very long video links

# 1.10.10 Release

## Highlights

- "Made for kids" and other restricted `YouTube` videos now play
- `Bilibili` videos now play in 1080p without logging in
- Fixed a crash on `Forge` when `Kotlin for Forge` is installed
- Fixed a crash on `Linux` systems with an old `libva`

## Client

### Improvements

- `yt-dlp` now gets a JavaScript runtime, which some `YouTube` videos need before they unlock their formats
- `Bilibili` videos now unlock 1080p without logging in
- Updated dependencies, including `Gradle` to 9.9.2

### Fixes

- Fixed "made for kids" `YouTube` videos never playing
- "Made for kids" `YouTube` videos now prefer DASH streams over muxed HLS
- Fixed an incompatibility with `Kotlin for Forge` that crashed the game on `Forge`
- Fixed the game crashing on `Linux` when hardware decoding is enabled and the system `libva` lacks `vaMapBuffer2`;
  VAAPI is now skipped there

## Server

No changes.

# 1.10.9 Release

## Highlights

- Fixed crashes on `Fabric` and `Forge` for 1.18.2, 1.19.4, and 1.20.1 versions

## Client

### Improvements

- Updated `Gradle` dependency to 9.9.0 and workflow runners

### Fixes

- Fixed `NoClassDefFoundError: java/lang/foreign/ValueLayout` error on `Fabric` and `Forge` for 1.18.2, 1.19.4, and
  1.20.1 versions wich caused the game to crash on startup

## Server

No changes.

# 1.10.8 Release

## Highlights

- Improved selection logic
- Marked API as stable

## Client

### Improvements

- Marked API as stable

## Server

### Improvements

- Improved selection logic

# 1.10.7 Release

## Highlights

- Playback fixes and minor improvements
- Updated `FFmpeg` to 9.0 on every platform
- API improvements

## Client

### Features

- Removed LOD feature that was introduced in 1.10.1
- API: added `Events`, a single way to listen to display events
- API: `Display.on(...)` and `Display.watch(...)` are deprecated in favor of `Display.events`

### Improvements

- Updated `FFmpeg` to 9.0 on every platform
- Already downloaded copies of `FFmpeg` are now replaced automatically when the mod moves to a new
  `FFmpeg` version, instead of being kept forever
- Changed order of version publishing
- Minor codebase improvements

### Fixes

- Fixed videos not playing at all on Intel Macs for anyone who hadn't downloaded `FFmpeg` yet
- Fixed video quality switching back and forth every few seconds at some distances
  ([#269](https://github.com/arnodoelinger/dreamdisplays/issues/269))
- API: fixed the API reporting a display as "preparing" while its video is already playing
  ([#268](https://github.com/arnodoelinger/dreamdisplays/issues/268))

## Server

### Features

- API: added `DreamDisplaysServer.events` to listen to a single type of display event
- API: added `DreamDisplaysServer.vetoes`: plugins can refuse a video change, creating a display or removing one before 
  it happens, with a reason shown to the player
- API: added `ServerDisplay.events` to listen to a single display; it ends by itself when the display is removed
- API: `DreamDisplaysServer.on(...)` is deprecated in favor of `DreamDisplaysServer.events`

# 1.10.6 Release

## Highlights

- Hotfix: crash on button click

## Client

### Fixes

- Fixed crash on button click ([#266](https://github.com/arnodoelinger/dreamdisplays/issues/266))
- Orient loading bar to display content rotation

## Server

No changes.

# 1.10.5 Release

## Highlights

- Added support for 1.18.2, 1.19.4, and 1.20.1 versions for both `Fabric` and `Forge` loaders and servers

## Client

### Features

- Added support for 1.18.2, 1.19.4, and 1.20.1 versions for `Fabric` and `Forge`

## Server

### Features

- Added support for 1.18.2, 1.19.4, and 1.20.1 versions for `Fabric`, `Forge`, and `Paper` servers

# 1.10.4 Release

## Highlights

- Selection particles now work on `Fabric` and `NeoForge` servers too
- Fixed `Quilt` support, both single-player and server
- Fixed missing chat colors in single-player
- Minor codebase, API improvements and other fixes

## Client

### Features

- API: added `dependsOn` to `@Addon`: an addon is enabled after the addons it depends on and disabled before them

### Improvements

- Updated dependencies
- Minor codebase improvements
- Minor improvements in API docs

### Fixes

- Fixed `Dream Displays`' single-player not working on `Quilt`
- Fixed the crosshair and HUD not hiding when looking at a display on `26.1.2`
- Removed a harmless "missing class" warning at startup on 1.21.1
- Fixed `Dream Displays` chat messages losing their colors in single-player

## Server

### Features

- Selection particles now also work on `Fabric` and `NeoForge` servers

### Improvements

- Minor codebase improvements

### Fixes

- Fixed `Dream Displays`' server side not starting on `Quilt`
- Fixed `particles_color` being ignored: the selection outline was always cyan

# 1.10.3 Release

## Highlights

- Synced playback now survives the Atlantic: no more endless skipping on slow or far-away connections
- Fixed "Unrecoverable stream failure" for Google Drive
- Minor codebase improvements

## Client

### Improvements

- Better transatlantic synchronization:
  - A synced display learns how long a jump takes on your connection and aims far enough ahead to land on time
  - If jumps still keep landing behind, it waits longer between them and accepts a few seconds of delay instead of
    skipping again and again
- Seeking in long Google Drive videos is about 3x faster

### Fixes

- Fixed synced videos skipping forward over and over (and sometimes never starting) when the video host is far away,
  e.g. American services for players in Europe
- Fixed "Unrecoverable stream failure" for Google Drive
  ([#261](https://github.com/arnodoelinger/dreamdisplays/issues/261))

## Server

### Improvements

- Everyone starts together: a new video on a `Synced` or `Broadcast` display waits 5 seconds so every viewer can buffer
  first, then starts for all at once
- Less network traffic for big audiences: synced displays send a keep-alive every 5 seconds instead of every 2 (pause,
  seek and video changes are still sent instantly)
- Minor codebase improvements

# 1.10.2 Release

## Highlights

- Experimental addons: you can build your own `Fabric` / `NeoForge` mod or `Paper` addon
- A much simpler experimental developer API

## Client

### Features

- Experimental addons:
  - Mark a class with `@Addon` and register it with `DreamDisplays.register(...)`
  - Works on the client, the server, or both
  - Everything an addon subscribes to is cleaned up automatically when it is disabled

### Improvements

- Much simpler developer API:
  - One entry point, `DreamDisplays`, instead of a set of service keys
  - A display is now a live object: `display.volume = 0.5f`, `display.play()`, `display.seek(30_000)`
  - Act on many displays at once: `DreamDisplays.displays.near(x, y, z, 32.0).pause()`
  - Subscriptions are grouped in a session and closed together; per-display ones end when the display is removed
  - Commands return a clear result, and a removed display never crashes your code
  - `onReady { }` lets your code wait until `Dream Displays` has loaded
- API for moving displays: `DreamDisplays.placements` tells `Dream Displays` where a display really is, and it is drawn, heard, clicked and culled there
- API for addon data on displays (`display.customData`) and public display position math
- The API is published as a separate artifact with sources, and now contains only what integrations can use

### Fixes

- API methods no longer have unreadable names in some cases

## Server

### Features

- Server API for `Paper`, `Fabric` and `NeoForge`
- Support experimental addons

# 1.10.1 Release

## Highlights

- Much better performance with many displays at once
- YouTube videos start and seek up to 5x faster
- `Youer` server crash fix

## Client

### Improvements

- YouTube videos start up to 5x faster: the picture no longer freezes on its first frame while the sound loads
- Seeking in YouTube videos resumes up to 5x faster
- Videos from every source start a bit faster: sound and picture now load at the same time
- Displays you are not looking at are no longer drawn or uploaded to the GPU
- Far and small displays now play at a lower resolution automaiccally
- Up to 9x less memory per far display, plus a shared memory limit for all displays
- Up to 30% less CPU for software video decoding when several displays play at once
- 4–10x fewer raycasts for 3D sound, and none at all for muted displays
- On 26.2 and newer, displays no longer create new GPU buffers every frame

### Fixes

- Fixed displays with `Auto` quality staying at a lower resolution after you walked away and came back
- Fixed the sound of some YouTube videos failing with a 403 error, which made the whole video reload

## Server

### Fixes

- Fixed `Youer` server crash ([#257](https://github.com/arnodoelinger/dreamdisplays/issues/257))

# 1.10.0 Release

## Highlights

- Curved displays: place them on stairs and slabs
- Subtitles support
- Keyboard shortcuts in the display menu
- `WorldGuard` support, with three access levels: `Everyone`, `Region members` and `Locked`
- `ClothConfig` support (settings screen)
- Players without the mod can now join `Fabric` servers running `Dream Displays`
- Major `Twitch` playback stability improvements
- Smoother playback, faster seeking, and lower CPU usage
- Volume normalization
- Support for Minecraft 26.3
- Improved `/display` command suggestions
- `/display fullscreen` now works in command blocks and the server console
- Simplified Chinese translation
- Dropped packet protocol v1 support
- Various fixes for display synchronization and playback

## Client

### Features

- Curved displays: now you can place them on stairs and slabs (server 1.10.0 or higher required)
- Added keyboard shortcuts to the display menu:
  - `Space`: play / pause
  - `←` / `→`: seek 5 seconds back / forward (15 seconds with `Shift`)
  - `↑` / `↓`: volume up / down by 5% (10% with `Shift`)
  - `M`: mute / unmute
  - `0`–`9`: jump to 0%–90% of the video
  - `F`: fullscreen
  - `P`: `Picture-in-Picture`
- Added subtitles support
- Added support for `WorldGuard` ([#194](https://github.com/arnodoelinger/dreamdisplays/issues/194))
- Replaced the display lock with three access levels: `Everyone`, `Region members` (WorldGuard) and `Locked`
- Removed the per-display render distance setting; displays now use the client's render distance instead
- Added Simplified Chinese translation ([#180](https://github.com/arnodoelinger/dreamdisplays/pull/180))
- Added experimental support for 26.3
- Now you can join `Fabric` running `Dream Displays` servers without `Dream Displays` installed (server 1.10.0 or higher
  required)
- Improved `/display` command suggestions and tab completion
- Added volume normalization
- Added a settings screen, opened from `Mod Menu` on `Fabric` or the mod list on `NeoForge` (needs `Cloth Config`)
- Dropped packet protocol v1 support: players can no longer join on servers with an ancient version

### Improvements

- Reduced CPU usage of video playback, especially on 4K videos
- Reduced CPU usage while `Picture-in-Picture` or the menu preview is open, and for paused displays or displays out of
  render distance
- Smoother video playback: each frame is now picked at the moment the game draws it, which removes micro-stutters
- Faster seeking: playback resumes as soon as both picture and sound are ready instead of after a fixed buffer
- Videos start a bit faster when several displays are loading at once
- Subtitles now load right away, even when many displays are loading at once
- Unstable streams now retry with growing pauses and show an error if they keep failing, instead of reloading forever
- Displays are now bounded by the simulation distance when it is shorter than the render distance
- Displays are now unaffected by outlines, and the vanilla block selection outline is hidden over displays
- Added stable support of `Window` mode on macOS
- `Twitch` stability improvements
- Improved stability during long watching sessions

### Fixes

- Fixed the game freezing when entering a world on some Windows setups
  ([#227](https://github.com/arnodoelinger/dreamdisplays/issues/227))
- Fixed the game crashing on Linux when opening the display menu while a video is playing
  ([#229](https://github.com/arnodoelinger/dreamdisplays/issues/229))
- Fixed the game crashing when the server crashes while a display is playing
- Fixed paused displays sometimes switching to "Waiting for video..." after a while
  ([#228](https://github.com/arnodoelinger/dreamdisplays/issues/228))
- Fixed the game crashing on 26.3 when a display is in view with `Improved Transparency` turned on
  ([#244](https://github.com/arnodoelinger/dreamdisplays/issues/244))
- Fixed displays turned off with `/display off` not turning back on after rejoining the world, and turning back on by
  themselves after a game restart ([#243](https://github.com/arnodoelinger/dreamdisplays/issues/243))
- Fixed videos from plain `http://` links not playing, with "Option tls_verify not found" in the log
  ([#246](https://github.com/arnodoelinger/dreamdisplays/issues/246))
- Fixed videos getting stuck at the end, with play / pause doing nothing until another video was selected
  ([#234](https://github.com/arnodoelinger/dreamdisplays/issues/234))
- Fixed emojis in video and stream titles showing up as boxes; they are now hidden
  ([#232](https://github.com/arnodoelinger/dreamdisplays/issues/232))
- Fixed a video jumping back to the start on some GPUs right after starting or rejoining
- Fixed a glitched first frame when opening `Picture-in-Picture` or the menu preview during playback
- Fixed a video sometimes never starting to load because a background check hung
- Fixed playback restarting itself a second after start when the first frame took longer to arrive
- Fixed the paused frame being lost when a timeline seek lands during pause
- Fixed volume and brightness showing odd values like 194% instead of 195%
- Fixed `Twitch` streams starting with a 30 second "Commercial Break in Progress" screen
  ([#231](https://github.com/arnodoelinger/dreamdisplays/issues/231))
- Fixed `Twitch` sound breaking up into short chunks and the picture stuttering after a stall or an ad break
  ([#231](https://github.com/arnodoelinger/dreamdisplays/issues/231))
- Fixed `Twitch` sound sometimes running a couple of seconds behind the picture
- Fixed many `Twitch` channels playing without sound and restarting over and over
- Fixed live streams sometimes taking 20 seconds of black screen to start on synced displays
- Fixed bad command suggestion syntax after creating a display

## Server

### Features

- Added curved displays support
- Dropped packet protocol v1 support: ancient client versions are no longer supported
- Added `WorldGuard` support and improved access logic
  ([#194](https://github.com/arnodoelinger/dreamdisplays/issues/194))
- Added Simplified Chinese translation ([#180](https://github.com/arnodoelinger/dreamdisplays/pull/180))
- Added experimental support for 26.3
- Players without the mod now can join `Fabric` servers that have `Dream Displays` installed
- `/display fullscreen` now supported for command blocks and the server console
  ([#248](https://github.com/arnodoelinger/dreamdisplays/issues/248))

### Improvements

- `/display` tab completion now covers every command and argument
- Improved the hint shown when creating a display, which now points at sneak + right click
- Displays are now bounded by the simulation distance when it is shorter than the render distance
- Added `WorldGuard` as an optional dependency in the workflow
- Added `LuckPerms` as an optional dependency for proxy in the workflow

### Fixes

- Fixed duplicated displays across servers when using a proxy
- Fixed `default_volume` not applying to newly created displays (`0` was dropped on the wire; 50 now matches the 50%
  client slider)
- Fixed `Fabric` and `NeoForge` servers crashing on startup when another mod that also bundles SQLite is installed
  ([#242](https://github.com/arnodoelinger/dreamdisplays/issues/242))
- Fixed `/display on` answering "already enabled" and doing nothing for players who rejoined with displays turned off
  ([#243](https://github.com/arnodoelinger/dreamdisplays/issues/243))
- Filtered out drop-column statements during schema migration
- Fixed the database connection pool leaking on plugin reload
- Fixed coroutine error when stopping the server
- Fixed rare `bStats` JSON warnings

# 1.10.0 Preview 4

## Highlights

- Major `Twitch` playback stability improvements
- Players without the mod can now join `Fabric` servers running `Dream Displays`
- Volume normalization
- Improved `/display` command suggestions
- `/display fullscreen` now works in command blocks and the server console
- Fixed a crash on Minecraft 26.3 with `Improved Transparency` enabled
- Fixed several display synchronization and playback issues

## Client

### Features

- Now you can join `Fabric` running `Dream Displays` servers without `Dream Displays` installed (server 1.10.0 Preview 4 or higher required)
- Improved `/display` command suggestions and tab completion
- Volume normalization

### Improvements

- `Twitch` stability improvements

### Fixes

- Fixed paused displays sometimes switching to "Waiting for video..." after a while ([#228](https://github.com/arnodoelinger/dreamdisplays/issues/228))
- Fixed the game crashing on 26.3 when a display is in view with `Improved Transparency` turned on ([#244](https://github.com/arnodoelinger/dreamdisplays/issues/244))
- Fixed displays turned off with `/display off` not turning back on after rejoining the world, and turning back on by themselves after a game restart ([#243](https://github.com/arnodoelinger/dreamdisplays/issues/243))
- Fixed videos from plain `http://` links not playing, with "Option tls_verify not found" in the log ([#246](https://github.com/arnodoelinger/dreamdisplays/issues/246))
- Fixed `Twitch` streams starting with a 30 second "Commercial Break in Progress" screen ([#231](https://github.com/arnodoelinger/dreamdisplays/issues/231))
- Fixed `Twitch` sound breaking up into short chunks and the picture stuttering after a stall or an ad break ([#231](https://github.com/arnodoelinger/dreamdisplays/issues/231))
- Fixed `Twitch` sound sometimes running a couple of seconds behind the picture
- Fixed many `Twitch` channels playing without sound and restarting over and over
- Fixed live streams sometimes taking 20 seconds of black screen to start on synced displays

## Server

### Features

- Players without the mod now can join `Fabric` servers that have `Dream Displays` installed
- `/display fullscreen` now supported for command blocks and the server console ([#248](https://github.com/arnodoelinger/dreamdisplays/issues/248))

### Improvements

- `/display` tab completion now covers every command and argument

### Fixes

- Fixed `Fabric` and `NeoForge` servers crashing on startup when another mod that also bundles SQLite is installed ([#242](https://github.com/arnodoelinger/dreamdisplays/issues/242))
- Fixed `/display on` answering "already enabled" and doing nothing for players who rejoined with displays turned off ([#243](https://github.com/arnodoelinger/dreamdisplays/issues/243))

# 1.10.0 Preview 3

## Highlights

- Curved displays
- Dropped packet protocol v1 support
- Keyboard shortcuts in the display menu
- Playback stability fixes
- Some fixes and minor improvements

## Client

### Features

- Curved displays: now you can place them on stairs and slabs (server 1.10.0 Preview 3 or higher required)
- Dropped packet protocol v1 support: players can no longer join on servers with an ancient version
- Added keyboard shortcuts to the display menu:
  - `Space`: play / pause
  - `←` / `→`: seek 5 seconds back / forward (15 seconds with `Shift`)
  - `↑` / `↓`: volume up / down by 5% (10% with `Shift`)
  - `M`: mute / unmute
  - `0`–`9`: jump to 0%–90% of the video
  - `F`: fullscreen
  - `P`: `Picture-in-Picture`

### Improvements

- Reduced CPU usage while `Picture-in-Picture` or the menu preview is open, especially on 4K videos
- Reduced CPU usage of paused displays and displays out of render distance
- Smoother video playback: each frame is now picked at the moment the game draws it, which removes micro-stutters
- Faster seeking: playback resumes as soon as both picture and sound are ready instead of after a fixed buffer
- Videos start a bit faster when several displays are loading at once
- Unstable streams now retry with growing pauses and show an error if they keep failing, instead of reloading forever
- Subtitles now load right away, even when many displays are loading at once
- Improved stability during long watching sessions

### Fixes

- Fixed the game freezing when entering a world on some Windows setups ([#227](https://github.com/arnodoelinger/dreamdisplays/issues/227))
- Fixed the game crashing on Linux when opening the display menu while a video is playing ([#229](https://github.com/arnodoelinger/dreamdisplays/issues/229))
- Fixed videos getting stuck at the end with play / pause doing nothing until another video was selected ([#234](https://github.com/arnodoelinger/dreamdisplays/issues/234))
- Fixed emojis in video and stream titles showing up as boxes; they are now hidden ([#232](https://github.com/arnodoelinger/dreamdisplays/issues/232))
- Fixed a video jumping back to the start on some GPUs right after starting or rejoining
- Fixed volume and brightness showing odd values like 194% instead of 195%
- Fixed a glitched first frame when opening `Picture-in-Picture` or the menu preview during playback
- Fixed videos sometimes never starting to load because a background check hung

## Server

### Features

- Curved displays support
- Dropped packet protocol v1 support: ancient client versions are no longer supported

# 1.10.0 Preview 2

## Highlights

- Added experimental support for 26.3 version
- Fixed duplicated displays on proxy
- Minor rendering fixes and other improvements

## Client

### Features

- Added experimental support for 26.3 version

### Improvements

- Added stabile support of `Window` mode on macOS

### Fixes

- Fixed a bug where changing the GUI scale while watching a Picture-in-Picture video caused the video to render incorrectly
- Fixed `&nbsp;` on the end of some subtitles
- Fixed subtitles blinking

## Server

### Features

- Added experimental support for 26.3 version

### Improvements

- Added `WorldGuard` as an optional dependency in workflow
- Added `LuckPerms` as an optional dependency for proxy in workflow

### Fixes

- Fixed duplicated displays across servers when using proxy
- Fixed `default_volume` not applying to newly created displays (`0` was dropped on the wire; 50 now matches the 50% client slider)

# 1.10.0 Preview 1

## Highlights

- Subtitles support
- Added `WorldGuard` support
- Replaced the display lock with three access levels: `Everyone`, `Region members` (WorldGuard) and `Locked`
- Added Simplified Chinese translation
- Fixes and improvements (like CPU reduction and displays being unaffected by outlines)

## Client

### Features

- Added subtitles support
- Added support for `WorldGuard` ([#194](https://github.com/arnodoelinger/dreamdisplays/issues/194))
- Replaced the display lock with three access levels: `Everyone`, `Region members` (WorldGuard) and `Locked`
- Removed per-display render distance setting; now displays use client's render distance instead
- Added Simplified Chinese translation ([#180](https://github.com/arnodoelinger/dreamdisplays/pull/180))

### Improvements

- Reduced CPU use of video playback
- Now displays are unaffected by outlines

### Fixes

- Fixed playback restarting itself a second after start when the first frame took longer to arrive
- Fixed the game crashing when the server crashes while a display is playing
- Fixed bad command suggestion syntax after creating a display

## Server

### Features

- Added support for `WorldGuard` ([#194](https://github.com/arnodoelinger/dreamdisplays/issues/194))
- Added Simplified Chinese translation ([#180](https://github.com/arnodoelinger/dreamdisplays/pull/180))

### Fixes

- Filter out drop-column statements during schema migration
- Fixed the database connection pool leaking on plugin reload
- Fixed coroutine error when stopping the server
- Fixed rare `bStats` JSON warnings

# 1.9.6 Release

## Highlights

- Minor display menu improvements and fixes
- Fixed bad selection logic when trying to create a display
- Fixed the picked audio track (language) not being remembered after rejoining
- Codebase improvements, minor refactor and updated dependencies

## Client

### Improvements

- Improved video suggestions panel scale on high GUI scale
- Next suggestions now loads earlier instead of right before you hit the end
- Smoother scrolling for video suggestions and the audio track dropdown
- Enhanced versionizing mechanism ([#210](https://github.com/arnodoelinger/dreamdisplays/pull/210))
- Codebase style improvements and minor refactor
- Updated `FFmpeg` from 8.1.0 to 9.0.0
- Updated project dependencies

### Fixes

- Fixed the picked audio track (language) not being remembered after rejoining, and videos now load directly on that track instead of switching to it right after starting
- Fixed no audio for players whose network setup can't reach the TLS ([#209](https://github.com/arnodoelinger/dreamdisplays/issues/209))
- Fixed videos failing to play entirely for players running an HTTP(S) proxy ([#218](https://github.com/arnodoelinger/dreamdisplays/issues/218))
- Fixed HUD elements (hotbar, health / hunger, chat, minimaps, ...) staying visible over fullscreen videos ([#213](https://github.com/arnodoelinger/dreamdisplays/issues/213))
- Fixed fullscreen videos looping forever even without the looped flag ([#214](https://github.com/arnodoelinger/dreamdisplays/issues/214))
- Pressing Esc on a non-forced fullscreen video now fully stops it (audio included) instead of just hiding it and reappearing 
  on rejoin ([#215](https://github.com/arnodoelinger/dreamdisplays/issues/215)) (server must be 1.9.6 or higher)
- Fixed suggestion thumbnails looking squashed on a squeezed strip on high GUI scale
- Fixed suggestion cards touching the scrollbar with no breathing room on a squeezed strip on high GUI scale
- Fixed video suggestions being covered by a black bar on `1.21.1` ([#208](https://github.com/arnodoelinger/dreamdisplays/issues/208))
- Use actual clicked block face for selection instead of player look direction ([#217](https://github.com/arnodoelinger/dreamdisplays/pull/217))
  (server must be 1.9.6 or higher)
- Resolve other platforms than YouTube using `/display video` command ([#207](https://github.com/arnodoelinger/dreamdisplays/pull/207))
  (server must be 1.9.6 or higher)

## Server

### Fixes

- Use actual clicked block face for selection instead of player look direction ([#217](https://github.com/arnodoelinger/dreamdisplays/pull/217))
- Resolve other platforms than YouTube using `/display video` command ([#207](https://github.com/arnodoelinger/dreamdisplays/pull/207))
- Pressing Esc on a non-forced fullscreen video now fully stops the session once nobody's left watching, instead of
  leaving it dismissed-but-alive to reappear on rejoin ([#215](https://github.com/arnodoelinger/dreamdisplays/issues/215))

# 1.9.5 Release

## Highlights

- Enhanced README file
- Rendering enhancements and fixes
- `NeoForge` `sqlite-jdbc` fix

## Client

### Improvements

- Enhanced README file ([#186](https://github.com/arnodoelinger/dreamdisplays/pull/186))

### Fixes

- Fixed displays turning into a black rectangle when seen through water or glass
- Fixed persistently mapped PBO frame uploads occasionally corrupting or freezing display textures on Windows ([#199](https://github.com/arnodoelinger/dreamdisplays/issues/199))

## Server

### Fixes

- Fixed the `NeoForge` server failing to start with a module resolution error when another mod also bundles `sqlite-jdbc` ([#201](https://github.com/arnodoelinger/dreamdisplays/issues/201))

# 1.9.4 Release

## Highlights

- Added support for Bilibili bangumi URLs (episodes and seasons / movies)
- Some visual and config fixes

## Client

### Improvements

- Added support for Bilibili bangumi URLs (episodes and seasons / movies) ([#188](https://github.com/arnodoelinger/dreamdisplays/issues/188))

### Fixes

- Fixed displays created in one dimension appearing at the same coordinates in every other dimension ([#192](https://github.com/arnodoelinger/dreamdisplays/issues/192))

## Server

### Fixes

- Fixed server config default volume not applied correctly ([#190](https://github.com/arnodoelinger/dreamdisplays/issues/190))
- Fixed user-edited language files being overwritten on every server start / reload

# 1.9.3 Release

## Highlights

- Hotfix: fixed displays being visible through blocks and losing their fog
- Fixed "Couldn't place player in world" error on some `Fabric` / `NeoForge` servers
- Live streams fixes

## Client

### Improvements

- Enlarged default Picture-in-Picture mode from 25% to 33% of screen width
- Improved shader support (now displays use shader's fog)
- Update `yt-dlp` binary every day instead of once per weak
- Shortened the drop-out when a live stream stops serving segments
- Bumped `NewPipeExtractor` version

### Fixes

- Fixed displays being visible through blocks and losing their fog
- Fixed live streams jittering in `Synced` / `Broadcast` playback mode ([#191](https://github.com/arnodoelinger/dreamdisplays/issues/191))
- Keep live streams playing past the first manifest and stop timeline drift correction on them ([#191](https://github.com/arnodoelinger/dreamdisplays/issues/191))

## Server

### Fixes

- Fixed "Couldn't place player in world" error on some `Fabric` / `NeoForge` servers

# 1.9.2 Release

## Highlights

- Performance improvements to frame scaling and pause / resume
- Displays now render on top of shaders instead of being affected by them
- Some improvements like a crash on newer `Velocity` versions
- Minor fixes and codebase refactoring

## Client

### Improvements

- Displays are no longer affected by shaders
- Pausing and resuming playback is now instant
- YouTube connections are pre-warmed on server join, cutting the delay before the first frame resolves
- Frame scaling now runs band-parallel across cores instead of on a single core
- Added `LuckPerms` as an optional dependency in the release workflow
- Removed unused suppression annotations and refactored minor stuff ([#183](https://github.com/arnodoelinger/dreamdisplays/pull/183))
- General codebase improvements ([#184](https://github.com/arnodoelinger/dreamdisplays/pull/184))

### Fixes

- Fixed clock jumps when pausing
- Fixed a frame nudge / jump right after resuming from pause
- Fixed duplicated translations on Crowdin

## Server

### Fixes

- Fixed `Velocity` support by using the correct inject annotation for newer versions ([#182](https://github.com/arnodoelinger/dreamdisplays/pull/182))

# 1.9.1 Release

## Highlights

- Native playback improvements, more smooth playback and near-instant seeking
- Low connection client improvements
- Minor fixes and improvements

## Client

### Improvements

- Native playback improvements
- Seeking is now near-instant, even when jumping far ahead or across a long video
- Videos now start playing with a small head start instead of racing the stream from the first frame, so an
  uneven connection no longer shows up as stutter
- Reduced the CPU work a playing display costs per video frame
- Stability improvements for low connection clients
- Security improvements for custom media
- Updated project dependencies and its usages
- Simplified codebase documentation
- Some codebase improvements and refactoring

### Fixes

- Fixed stuttering during the first seconds of playback, and again for several seconds after each seek
- Fixed the picture freezing, or crawling at a few frames per second, whenever playback fell behind the sound
- Fixed playback occasionally stopping with an unrecoverable stream error after seeking

## Server

### Improvements

- Security improvements for custom media

# 1.9.0 Release

## Highlights

- Custom media support: paste a direct link, or file-host (Google Drive, Dropbox, imgur, etc.) share link, and play it on
  a display
- Full Twitch, Vimeo, Kick, and Bilibili support
- `NeoForge` server support, including single-player
- New `Fullscreen` and `Borderless` display modes, with a new `/display fullscreen` command for events and presentations
- Proxy support: `Bungeecord` & `Velocity` for all popular server software
- 3D acoustics for displays: occlusion, air absorption, and raytraced room reverb
- Audio track selector: select your language right in the display menu!
- Filter button: filter out unwanted suggestions
- New `/display schedule` and `/display name` commands
- Full `LuckPerms` support on `Fabric` / `NeoForge` servers
- Added YouTube chapter markers
- Improved `Dream Displays` wiki
- Various other fixes and improvements

## Client

### Features

- `NeoForge` server support (including single-player) ([#95](https://github.com/arnodoelinger/dreamdisplays/issues/95))
- Full Twitch support
- New Borderless and Fullscreen display modes, with a new `/display fullscreen` command for events and presentations
  ([#135](https://github.com/arnodoelinger/dreamdisplays/pull/135))
- Added custom video support and file-host share link support (Google Drive, Dropbox, imgur, etc.) — paste a direct link
  to any video and play it on a display (server must be 1.9.0 or higher)
- Added Twitch, Kick, Vimeo, and Bilibili support ([#129](https://github.com/arnodoelinger/dreamdisplays/pull/129), [#129](https://github.com/arnodoelinger/dreamdisplays/pull/156), [#173](https://github.com/arnodoelinger/dreamdisplays/issues/173))
- Added 3D acoustics for displays: sound is muffled by walls (occlusion), loses highs over distance (air absorption),
  and picks up room / cave reverberation raytraced from nearby blocks and their material; e.g., stone reflects, wool
  absorbs ([#147](https://github.com/arnodoelinger/dreamdisplays/pull/147))
- Added an audio track selector, so you can pick your language right in the display menu
  ([#149](https://github.com/arnodoelinger/dreamdisplays/pull/149))
- Added `/display schedule` command to schedule a video to play at a specific time
- Added `/display name` command ([#151](https://github.com/arnodoelinger/dreamdisplays/pull/151))
- Changed some display commands syntax: now you can choose the display by its ID or by looking at it and typing "this"
- Added support for saving and restoring the last known playback position everywhere, and each display's custom render
  distance across game restarts
- Added distance-based quality: a display now steps its video quality down as you move away from it (one step at 66% of
  its render distance, two steps at 75%)
- Added YouTube chapter markers
- Added a filter button
- Added click sounds when clicking buttons in the display menu
- Gray-out only seekbar and near buttons when the display isn't ready yet, instead of the whole menu
- Added [Crowdin](https://crowdin.com/project/dreamdisplays) integration
  ([#141](https://github.com/arnodoelinger/dreamdisplays/pull/141))
- Brought back `NeoForge` 1.21.11 releases to the [corporate ad dispenser](https://www.curseforge.com/)

### Improvements

- Improved displays performance ([#131](https://github.com/arnodoelinger/dreamdisplays/pull/131))
- Reduced native decode-path overhead on every frame, for smoother in-process playback
- Increased stall watchdog threshold from 30 to 45 seconds to avoid false positives on slow networks
- Added scrubbing preview on the seek bar (frame preview on hover)
- Repeat all videos for all platforms on every playback mode (server must be 1.9.0 or higher)
- Renamed the `Synchronization` setting to `Playback mode` and its tooltip now briefly explains each mode (`Local`,
  `Synced`, `Broadcast`)
- Default video quality is now 1080p instead of 720p, falling back to the closest available lower quality when 1080p
  isn't offered
- Raised the `Broadcast` quality cap from 360p to 720p
- The quality performance warning in the display menu now only appears above 1080p instead of at 1080p and up
- Enhanced UI components ([#148](https://github.com/arnodoelinger/dreamdisplays/pull/148))
- Now recommendations are endlessly scrolling
- Enhanced ambient grid ([#136](https://github.com/arnodoelinger/dreamdisplays/pull/136))
- All sliders now have snap behavior and fixed subdivisions for better precision
- Improved popout context menu positioning
- Improved scrollbars: now you can drag them
- Retry on "Not all references are available" error instead of fatal erroring
- Removed the greyed-out buttons state while a display isn't ready yet
- Added an author's avatar and a verified badge next to their name
- Enhanced cursor handling for 1.21.11
- Improved `Gradle` build system, so it looks less like a frankenstein
  ([#150](https://github.com/arnodoelinger/dreamdisplays/pull/150))
- Improved platform resources structure
- Codebase improvements: more Kotlin analogues instead of Java imports, optimized imports
- Improved KDoc documentation in the codebase
- Improved wiki

### Fixes

- Fixed video sometimes freezing indefinitely
- Fixed a `Synced` / `Broadcast` display sometimes getting stuck on "Waiting for video..." forever
  ([#138](https://github.com/arnodoelinger/dreamdisplays/issue/138))
- Fixed "Unrecoverable stream failure" error when using Iris shaders
  ([#146](https://github.com/arnodoelinger/dreamdisplays/issue/146))
- Fixed live resume, live quality switches, and stall recovery blocking every other play / pause / seek / etc. action on
  the display for the whole network re-resolve
- Fixed some videos getting a permanently broken stream (403 Forbidden) instead of falling back to a working one
- Fixed retries being silently unlimited when a resolved stream failed to open right away
- Fixed the background quality refresher endlessly restarting a live stream when the closest available rendition didn't
  exactly match the requested quality
- Fixed video getting stuck when seeking right after changing quality
  ([#121](https://github.com/arnodoelinger/dreamdisplays/issues/121))
- Fixed a failed quality switch permanently blocking re-selecting that same quality
- Loop `Local` displays on instead of freezing
- Fixed disappearing suggestions in some cases after a stutter / lag spike, requiring a seek to unstick it
- Fixed disappearing video preview when pausing and returning to the menu
- Fixed restoring display snapshots from prior sessions
- Fixed a display first sighted outside the client's render distance staying invisible until the server's next periodic
  broadcast
- Fixed a stale pre-seek frame occasionally slipping through and briefly rewinding the picture right after a seek
- Fixed the reappearance bridge occasionally playing audio from just before a seek instead of the resumed position
- Fixed occasional stutter and dropped opening frames right after opening or seeking a video, caused by a leftover
  `FFmpeg` buffering flag
- Fixed the warm-park pool TTL being too short
- Fixed the display menu's video preview being fit to the display's own block shape instead of the video's aspect ratio
- Fixed audio diagnostics from a just-ended session occasionally being spliced into the next one's error report
- Suppressed repeat media errors for 15 s after retry

## Server

### Features

- Support `Bungeecord` and `Velocity`
- `NeoForge` server support ([#95](https://github.com/arnodoelinger/dreamdisplays/issues/95))
- New command: `/display fullscreen` for events and presentations
  ([#135](https://github.com/arnodoelinger/dreamdisplays/pull/135))
- Full `LuckPerms` support on `Fabric` / `NeoForge` servers
  ([#128](https://github.com/arnodoelinger/dreamdisplays/pull/128))
- Added a `[custom_media]` config section and a `dreamdisplays.custom` permission to control whether players may play
  their own links (Vimeo, Kick, and direct files), with optional per-host allow / blocklists
- `/display video` now accepts any supported link, not only YouTube URLs
- Added `max_displays_per_player` config limit and wired up the `create_bypass` permission and
  `fullscreen.quality_cap` setting
- Added explosion protection for `Fabric` and `NeoForge` servers

### Improvements

- Reduced per-player memory overhead on long-running servers with many unique joins
- `Dream Displays` security improvements
- Added a `storage.use_ssl` option in `config.toml` to enable TLS on the `MySQL` connection (was hardcoded off)
- Repeat all videos for all platforms on every playback mode
  ([#127](https://github.com/arnodoelinger/dreamdisplays/pull/127))
- `Fabric` / `NeoForge` server display deletion now notifies nearby clients itself, matching `Paper`, so a future caller
  can't forget to broadcast
- `/display delete` is now available to everyone for their own displays
- Added hover and preview fade effects, plus a ghost handle, to the seekbar
- More modularization and cleanup, more Kotlin analogues instead of Java imports, optimized imports
- Improved KDoc documentation in the codebase
- Improved wiki

### Fixes

- Fixed display areas not being protected from enderman pickup, wither / silverfish breaking blocks, fire, and
  self-exploding blocks (beds, respawn anchors)
- Fixed some display commands being accepted from a player who isn't actually near the display
- Fixed a forced-locked `Broadcast` display being switchable back to another mode
- Fixed a reported video duration being trusted from any player anywhere on the server
- Fixed the Picture-in-Picture pin packet being able to flood the server with disk writes
- Now fullscreen command flags are fixed to stop command-tree blowup on join
  ([#164](https://github.com/arnodoelinger/dreamdisplays/issue/164))
- Fixed displays removed by the startup material-validation sweep not telling online players to forget them, leaving
  ghost displays until reconnect
- Fixed deleted displays leaking their legacy v1 sync state, which kept being carried by the periodic broadcast
- Fixed the staggered display list send to a joining player not stopping when the player disconnected mid-send

# 1.9.0 Preview 5

## Highlights

- Hotfix: fixed explosion display protection mixin crash
- Fixed audio issues in `Fabric` 1.21.1 & 1.21.11 versions

## Client

### Features

- Added volume normalization: quiet and loud videos now play at about the same loudness, so the volume no longer has to be changed between them. On by default, `audio-normalization` in `config.yml` turns it off ([#233](https://github.com/arnodoelinger/dreamdisplays/issues/233))

### Fixes

- Fixed audio issues when in `Enhanced` / `Advanced` 3D audio mode for `Fabric` 1.21.1 & 1.21.11 versions
- Fixed playback picked the lowest-bitrate rendition of an untagged track

## Server

### Fixes

- Fixed explosion display protection mixin crash ([#161](https://github.com/arnodoelinger/dreamdisplays/issue/161))

# 1.9.0 Preview 4

## Highlights

- Custom videos: paste a direct link to any video and play it on a display
- File-host share link support — Google Drive, Dropbox, imgur, etc.
- Kick and Vimeo support
- Filter button
- Some fixes and improvements

## Client

### Features

- Added custom video support, so you can paste a direct link to any video and play it on a display (server must be 1.9.0
  or higher)
- Added file-host share link support — Google Drive, Dropbox, imgur, etc. (server must be 1.9.0 or higher)
- Added Kick support
- Added Vimeo support
- Added filter button

### Improvements

- Repeat all videos for all platforms on every playback mode (server must be 1.9.0 or higher)

## Server

### Features

- Added a `[custom_media]` config section and a `dreamdisplays.custom` permission to control whether players may play
  their own links (Vimeo, Kick, and direct files), with optional per-host allow / blocklists
- `/display video` now accepts any supported link, not only YouTube URLs
- Added `max_displays_per_player` config limit and wired up the `create_bypass` permission and `fullscreen.quality_cap`
  setting
- Add explosion protection for `Fabric` and `NeoForge` servers

### Improvements

- Repeat all videos for all platforms on every playback mode

### Fixes

- Fixed the Picture-in-Picture pin packet being able to flood the server with disk writes
- Fixed a reported video duration being trusted from any player anywhere on the server
- Fixed some display commands being accepted from a player who isn't actually near the display
- Fixed a forced-locked `Broadcast` display being switchable back to another mode
- Fixed display areas not being protected from enderman pickup, wither / silverfish breaking blocks, fire, and
  self-exploding blocks (beds, respawn anchors)
- Fixed HTTP responses (media metadata, thumbnails, resolved segments) being buffered into memory with no size limit
- Fixed Velocity / proxy disconnect from unsynced fullscreen command argument type
  ([#138](https://github.com/arnodoelinger/dreamdisplays/issue/153))

# 1.9.0 Preview 3

## Highlights

- 3D audio support
- Language selector right in the display menu
- Now recommendations are endlessly scrolling
- [Crowdin](https://crowdin.com/project/dreamdisplays) platform integration
- Fixed some bugs, including crash on `Fabric` 1.21.11
- New Gradle build system
- Some other minor improvements

## Client

### Features

- Added 3D acoustics for displays: sound is now muffled by walls (occlusion), loses highs over distance (air
  absorption), and picks up room / cave reverberation raytraced from nearby blocks and their material; e.g., stone
  reflects, wool absorbs ([#147](https://github.com/arnodoelinger/dreamdisplays/pull/147))
- Added audio track selector, so you can select your language right in the display menu
  ([#149](https://github.com/arnodoelinger/dreamdisplays/pull/149))
- Added subtitles support ([#151](https://github.com/arnodoelinger/dreamdisplays/pull/151))
- Added click sounds when clicking on buttons in the display menu
- Added [Crowdin](https://crowdin.com/project/dreamdisplays) integration
  ([#141](https://github.com/arnodoelinger/dreamdisplays/pull/141))

### Improvements

- Enhanced UI components ([#148](https://github.com/arnodoelinger/dreamdisplays/pull/148))
- Now recommendations are endlessly scrolling
- Enhanced cursor handling for 1.21.11
- Improved popout context menu positioning
- Improved scrollbars: now you can drag them
- Retry on "Not all references are available" error instead of fatal erroring
- Removed greying out buttons feature when the display is not ready yet
- Added author's avatar by their name
- Added verified badge by author's name
- Improved Gradle build system, so that looks less like a frankenstein
  ([#150](https://github.com/arnodoelinger/dreamdisplays/pull/150))
- Improved platform resources structure
- Use more Kotlin analogues instead of Java imports
- Optimized imports

### Fixes

- Fixed "Unrecoverable stream failure" error when using Iris shaders
  ([#146](https://github.com/arnodoelinger/dreamdisplays/issue/146))
- Fixed a `Synced` / `Broadcast` display sometimes getting stuck on "Waiting for video..." forever
  ([#138](https://github.com/arnodoelinger/dreamdisplays/issue/138))
- Fixed disappearing video preview when pausing and returning to the menu
- Fixed video sometimes freezing indefinitely
- Fixed disappearing suggestions in some cases after a stutter / lag spike, requiring a seek to unstick it
- Fixed retries being silently unlimited when a resolved stream failed to open right away
- Fixed some videos getting a permanently broken stream (403 Forbidden) instead of falling back to a working one
- Loop `Local` displays on instead of freezing

## Server

### Fixes

- Fixed crash on `Fabric` 1.21.11 caused by invalid `BareTokenArgumentType` registration
  ([#137](https://github.com/arnodoelinger/dreamdisplays/issue/137))
- Use more Kotlin analogues instead of Java imports
- Optimized imports

# 1.9.0 Preview 2

## Highlights

- Hotfix: fixed an issue that could significantly increase world loading times for all players
- Brought back `NeoForge` 1.21.11 releases to the [corporate ad dispenser](https://www.curseforge.com/)
- Now you can set video URL in `/display fullscreen` command
- Some other minor improvements

## Client

### Features

- Brought back `NeoForge` 1.21.11 releases to the [corporate ad dispenser](https://www.curseforge.com/)

### Improvements

- Renamed the `Synchronization` setting to `Playback mode` and its tooltip now briefly explains each mode
- (`Local`, `Synced`, `Broadcast`)
- Fullscreen displays in Picture-in-Picture mode are now 33% bigger
- Now fullscreen and Picture-in-Picture displays survive rejoins
- Updated messages mentioning `YouTube` to also reflect `Twitch` support

## Server

### Improvements

- Enhanced target selector format for `/display fullscreen` (e.g. `@a` no longer needs quotes)
- Added `url` option for `/display fullscreen`
- Added `/display fullscreen` to `/display help`, and incomplete `/display fullscreen` commands now show its usage
  instead of a generic error
- Updated messages mentioning `YouTube` to also reflect `Twitch` support
- Added hover and preview fade effects to seekbar
- Added ghost handle when seeking

### Fixes

- Fixed an issue that could significantly increase world loading times
- Fixed players being unable to join at all right after the previous fix, caused by the new `/display fullscreen`
  selector format

# 1.9.0 Preview 1

## Highlights

- `NeoForge` server support, including single-player
- Full Twitch support alongside YouTube
- New `/display fullscreen` command, great for events and presentations
- Scrubbing preview on the seek bar
- Full `LuckPerms` integration
- UI, resolving, codebase improvements and some bugfixes

## Client

### Features

- `NeoForge` server support (including single-player) ([#95](https://github.com/arnodoelinger/dreamdisplays/issues/95))
- Full Twitch support ([#129](https://github.com/arnodoelinger/dreamdisplays/pull/129))
- New Borderless and Fullscreen display modes ([#135](https://github.com/arnodoelinger/dreamdisplays/pull/135))
- New command: `/display fullscreen` for events and presentations
  ([#135](https://github.com/arnodoelinger/dreamdisplays/pull/135))
- Added support for saving and restoring the last known playback position everywhere
- Added support for saving and restoring each display's custom render distance across game restarts

### Improvements

- Enhanced UI components
- Now all sliders have snap behavior and fixed subdivisions for better precision
- Improved displays performance ([#131](https://github.com/arnodoelinger/dreamdisplays/pull/131))
- Added scrubbing preview on the seek bar (frame preview on hover)
- Reduced native decode-path overhead on every frame, for smoother in-process playback
- Increased stall watchdog threshold from 30 to 45 seconds to avoid false positives on slow networks
- Enhanced ambient grid ([#136](https://github.com/arnodoelinger/dreamdisplays/pull/136))
- Codebase improvements

### Fixes

- Fixed restoring display snapshots from prior sessions
- Fixed the background quality refresher endlessly restarting a live stream when the closest available rendition didn't
  exactly match the requested quality
- Fixed the display menu's video preview being fit to the display's own block shape instead of the video's aspect ratio
- Fixed video getting stuck when seeking right after changing quality
  ([#121](https://github.com/arnodoelinger/dreamdisplays/issues/121))
- Fixed a stale pre-seek frame occasionally slipping through and briefly rewinding the picture right after a seek
- Fixed a failed quality switch permanently blocking re-selecting that same quality
- Fixed the reappearance bridge occasionally playing audio from just before a seek instead of the resumed position
- Fixed live resume, live quality switches, and stall recovery blocking every other play / pause / seek / etc. action on
  the display for the whole network re-resolve
- Fixed a display first sighted outside the client's render distance staying invisible until the server's next periodic
  broadcast
- Fixed audio diagnostics from a just-ended session occasionally being spliced into the next one's error report
- Fixed occasional stutter and dropped opening frames right after opening or seeking a video, caused by a leftover
  `FFmpeg` buffering flag
- Fixed the warm-park pool TTL being too short

## Server

### Features

- `NeoForge` server support ([#95](https://github.com/arnodoelinger/dreamdisplays/issues/95))
- Full `LuckPerms` support on `Fabric` / `NeoForge` servers
  ([#128](https://github.com/arnodoelinger/dreamdisplays/pull/128))
- New command: `/display fullscreen` for events and presentations
  ([#135](https://github.com/arnodoelinger/dreamdisplays/pull/135))

### Improvements

- `/display delete` is now available to everyone for their own displays
- Codebase improvements: more modularization and cleanup
  ([#127](https://github.com/arnodoelinger/dreamdisplays/pull/127))
- `Fabric` / `NeoForge` server display deletion now notifies nearby clients itself, matching `Paper`, so a future caller
  can't forget to broadcast
- Added a `storage.use_ssl` option in `config.toml` to enable TLS on the `MySQL` connection (was hardcoded off)
- Reduced per-player memory overhead on long-running servers with many unique joins
- Dream Displays security improvements
- Codebase improvements

### Fixes

- Fixed displays removed by the startup material-validation sweep not telling online players to forget them, leaving
  ghost displays until reconnect
- Fixed deleted displays leaking their legacy v1 sync state, which kept being carried by the periodic broadcast
- Fixed the staggered display list send to a joining player not stopping when the player disconnected mid-send

# 1.8.8 Release

## Highlights

- UI improvements like gradient fill, shimmer effects, and more place for suggestions
- Enhanced media player stability and performance; now seeks are smoother and faster
- Enhanced native logging and error handling
- Fix `Fabric` 1.21.1 display rendering
- Fixed some minor issues and edge cases

## Client

### Features

- Added gradient fill and shimmer effects for thumbnails and loading states

### Improvements

- Pausing now keeps the decoder warm on every pipeline, so resume is instant instead of restarting the stream
- Seeking no longer tears the whole session down before reconnecting: the picture holds its last frame while the target
  position warms up in the background, then jumps — including the loop wrap-around in synced / broadcast modes
- The first decoded frame is now shown immediately on start and seek instead of waiting for the playback cushion to fill
- Stream startup got faster: `FFmpeg` no longer probes the container with its default 5 MB / 5 s window
- Stall recovery now reconnects in the background while the picture holds its last frame instead of blanking
- Reduced render overhead on 26.x versions
- Removed unreachable frame-resize handling from the video reader loop
- Updated the in-process YouTube resolver `NewPipeExtractor`
- Enhanced `LAV` decoder with cached packets
- Enhanced natives logging and error handling
- Enhanced thumbnail's quality

### Fixes

- Fixed `Fabric` 1.21.1 display rendering
- Fixed two different videos sharing the same thumbnail when their IDs differed only by letter case
- Fixed a failed thumbnail registration being able to crash the game
- Fixed a rare race during quality switches that could destroy the live display textures and leave the screen rendering
  through dead handles
- Fixed display teardown leaving already-freed textures reachable, which could lead to rendering through dead handles
- Fixed player initialization callbacks getting lost when registered right as initialization finished
- Fixed the reappearance audio bridge potentially starting mid-sample, which could produce noise
- Fixed several retrying displays being able to block every other display's initialization
- Fixed leaked `yt-dlp` subprocesses when the fast in-process resolver crashed mid-race

## Server

### Fixes

- Fixed displays with long URLs on `MySQL`
- Fixed display deletion logic and enhanced `Multiverse`-like projects compatibility
- Fixed legacy sync packets being able to store an arbitrarily large video duration on the server

# 1.8.7 Release

## Highlights

- Hotfix for 1.21.1 servers
- Fixed video freezing / losing audio after seeking
- Fixed default volume protocol
- Better shaders compatibility

## Client

### Improvements

- Enhanced compatibility with specific shaders

### Fixes

- Fixed default volume protocol that was not working
- Fixed video freezing / losing audio after seeking or pausing when the selected quality isn't actually available
  ([#121](https://github.com/arnodoelinger/dreamdisplays/issues/121))
- Fixed video restarting right at the end of a video when the audio track finished a moment before the video did
- Fixed z-fighting when player is very far away from the display

## Server

### Fixes

- Fixed Java 25 conflict in 1.21.1
- Fixed default volume protocol that was not working
- Fixed doubled message about plugin's startup

# 1.8.6 Release

## Highlights

- Hotfix for `Fabric` 1.21.11 & 26.1.2

## Client

### Improvements

- Enhanced versionizing for Modrinth and GitHub releases

### Fixes

- Fix critical crash for `Fabric` 1.21.11 & 26.1.2 ([#118](https://github.com/arnodoelinger/dreamdisplays/issues/118))

## Server

No changes.

# 1.8.5 Release

## Highlights

- 1.21.1 support
- All displays now default to 50% volume
- Fix critical crash on `Fabric`
- Some fixes and codebase improvements

## Client

### Features

- Added support for Minecraft 1.21.1

### Improvements

- All displays now default to 50% volume
- Previews have replaced snapshots
- Now versions have pretty style format
- Discord publisher integration
- Replaced `GSON` library with `kotlinx.serialization` for better maintainability and performance
- Enhanced safety comments in unsafe blocks in Rust natives
- Changed author's name arsmotorin to arnodoelinger
- Some dependecies updates

### Fixes

- Fixed Picture-in-Picture playing ahead of the in-world display; it now stays in sync
- Fixed critical crash when trying to delete an invalid display in single-player on `Fabric`

## Server

### Features

- Added support for Minecraft 1.21.1
- Added `default_volume` option in `config.toml`, so server owners can now set the default volume for all players

### Improvements

- Previews have replaced snapshots
- Now versions have pretty style format
- Replaced `GSON` library with `kotlinx.serialization` for better maintainability and performance

### Fixes

- Fixed critical crash when trying to delete an invalid display on `Fabric` servers

# 1.8.4 Release

## Client

### Improvements

- Improved experimental API
- Readded 26.2 version to `Paper` building system
- Improved media playback smoothness, especially around frame pacing and short playback stalls
- Improved pause and resume behavior, including warm resume for supported sessions
- Improved video loading, thumbnails, search suggestions, and replay caches for faster repeated loads
- Improved media links, network requests, and JSON handling for more consistent video resolving
- Improved local display settings saving so settings survive crashes and future updates better
- Reduced extra background threads in media tasks
- Synced and broadcast displays now default to 50% volume instead of 100%
- Improved Dream Displays security

### Fixes

- Fixed incompatibilities with high-quality shaders ([#108](https://github.com/arnodoelinger/dreamdisplays/issues/108))
- Fixed unnecessary sync corrections while media is paused or parked
- Fixed a rare internal service lookup issue that could affect features with multiple service implementations

## Server

### Improvements

- Improved experimental API
- Improved report cooldown handling under repeated report attempts
- Improved media links, network requests, and JSON handling for server-side media features
- Improved saved display storage so display data is safer across restarts and crashes
- The mod update notification is now shown once per server session
- Improved Dream Displays security

### Fixes

- Fixed several report cooldown edge cases
- Fixed the mod update notification formatting on `Fabric` servers
- Fixed several packet protocol v2 validation edge cases during connection and packet decoding
- Fixed audio-language validation before saving and rebroadcasting it
- Fixed a rare internal service lookup issue that could affect features with multiple service implementations

# 1.8.3 Release

## Client

### Improvements

- Improved experimental API
- Hardened background maintenance tasks against hanging the game on exit
- Reworked background networking, thumbnail, and cache work onto a unified coroutine scheduler for cleaner shutdown and
  fewer idle threads
- Display targeting now only triggers on the screen's own block face instead of the whole block
- Enhanced documentation in codebase
- Updated version dependencies
- Improved Dream Displays security

### Fixes

- Fixed 360p quality lock in some cases
- Fixed the display menu preview blitting a just-released texture during a quality switch, causing repeated "Missing
  resource" warnings and a GL error

## Server

### Improvements

- Improved experimental API
- Improved display data saving
- Improved version parsing
- Moved webhook reports and `Fabric` database saves off the main server thread
- Enhanced documentation in codebase
- Updated version dependencies
- Improved Dream Displays security

### Fixes

- Fixed periodic display / player update ticks running on an async scheduler on `Paper` servers
- Fixed unsafe async `Bukkit` / `Paper` API usage
- Fixed displays not being saved until the server shuts down cleanly, so a crash could lose newly created or edited
  displays
- Fixed display owners on `Paper` servers needing extra permission to delete their own display, unlike `Fabric`
- Fixed a malformed legacy network packet being able to crash decoding instead of being safely rejected
- Fixed broadcast displays briefly losing their quality clamp right after reconnecting until the server resent it
- Fixed the display cache file being able to get corrupted if the game / server crashed mid-save
- Fixed a race that let concurrent reports slip past the report cooldown
- Fixed default permissions; (local), synced and broadcast are for all players, no only for OPs

# 1.8.2 Release

## Client

### Improvements

- YouTube videos now load a bit faster
- Smoothed out a brief stutter that could happen right when a video changed
- Tightened how video links are handled, with length limits and network-only access to keep them from being abused
- Enhanced error screen when video loading fails
- Enhanced video loading animation
- Added 26.2 version to Paper building system
- Improved Dream Displays security

### Fixes

- Fixed audio cutting out after about 10 seconds ([#107](https://github.com/arnodoelinger/dreamdisplays/pull/107))
- Fixed repeating video playback in local playback mode

## Server

### Improvements

- Players can no longer spam the report system
- Improved Dream Displays security

# 1.8.1 Release

## Client

### Features

- Added experimental support of native optimizations for 1.21.11

### Improvements

- Improved translations for Russian and Ukrainian languages
- Improved `FFmpeg` download logging and unpacking flow
- Adopted Rust 2024 edition for natives and enhanced log handling

### Fixes

- Fixed vertex format crash on `Fabric` 1.21.11
- Reduced log spam

## Server

### Improvements

- Improved translations for Russian and Ukrainian languages

### Fixes

- Single-player displays are now stored per-world instead of the global database
- Replaced hardcoded max dimensions with placeholders

# 1.8.0 Release

## Highlights

- Added support for Minecraft 26.2
- Brought back Minecraft 1.21.11 support ([#91](https://github.com/arnodoelinger/dreamdisplays/pull/91))
- Added a native Rust media pipeline with `FFmpeg` and in-process LAV decoding
- Added stable `Vulkan` support for display rendering (`OpenGL` rendering is still supported)
- Replaced the old synchronization mode with new local, synced, and broadcast playback modes
- Added a new packet protocol v2
- Reduced CPU usage by up to 50–70× on tested hardware scenarios (Java 25 required)
- Improved video stream resolving speed by up to 10–12× in supported cases

## Client

### Features

- Added support for Minecraft 26.2
- Brought back Minecraft 1.21.11 support ([#91](https://github.com/arnodoelinger/dreamdisplays/pull/91))
- Added a new packet protocol v2
- Added fallback support for protocol v1, but v1 is now deprecated and will be removed in the future
- Introduced an unstable client-side API that will be scaled in the future
- Switched the multiversion system to `Stonecutter`, so old versions will be supported too
- Added stable `Vulkan` support for display rendering (`OpenGL` rendering is still supported)
- Replaced the old synchronization mode with new playback modes (server 1.8.0+ required)
- Added local, synced, broadcast playback modes (server 1.8.0+ required)
- Support vertical displays (server 1.8.0+ required)
- Added a native Rust media pipeline
- Integrated `FFmpeg` into the native media pipeline
- Added in-process LAV backend for video decoding
- Added GPU YUV / NV12 rendering path
- Added planar display textures for native video frames
- Added dynamic frame format support for native video frames
- Added improved cursor handling in the display menu
- Increased the default render distance to 96 blocks
- Switched display visibility logic from block-based checks to chunk-based checks
- Increased the effective display rendering range from 2 chunks to 12 chunks
- Reduced CPU usage by up to 50× on tested mid-range hardware scenarios (Java 25 required)
- Reduced CPU usage by up to 70× on tested low-end hardware scenarios (Java 25 required)
- Improved video stream resolving speed by up to 10–12× in supported cases
- Added seamless and faster video quality changes
- Improved shader compatibility
- Added more anonymous telemetry data to improve development, compatibility, and stability
- Added a fresher mod icon
- Improved several menu icons

### Improvements

- Improved media player performance thanks to the native media pipeline
- Improved video frame processing stability
- Improved brightness handling in the video frame pipeline
- Added a more efficient native video frame path
- Reduced expensive CPU-side frame conversion work
- Improved GPU upload behavior for video frames
- Improved realtime-safe stream selection
- 60 FPS stream selection is now opt-in
- Improved `yt-dlp` quality fallback logic
- Improved `yt-dlp` resolver failure handling
- Improved video startup behavior when stream resolving fails
- Improved detection of DRM-protected videos
- DRM-protected videos now fail faster and more gracefully
- Improved cookie handling
- Improved process management for external media tools
- Improved display rendering stability on larger displays
- Improved display rendering stability at longer distances
- Improved compatibility with shader mods
- Improved compatibility with `VulkanMod`
- Improved Picture-in-Picture display sizing logic
- Improved display menu behavior on different GUI scales
- Improved display menu icon behavior
- Improved locked display handling
- Improved temporary focus mute behavior
- Improved unsafe filename handling for server display cache files
- Improved client texture creation validation
- Replaced the old `AbstractConfig` usage with the default config implementation
- Replaced custom logging usage with LoggerFactory
- Reorganized the project structure
- Improved Gradle configuration
- Improved workflows
- Improved the publishing system
- Removed old Gradle cache configuration
- Removed INotSleep's utils
- Simplified multiple internal code paths
- Cleaned up old compatibility code
- Updated dependencies
- Added many small internal cleanups, simplifications, and stability improvements

### Fixes

- Fixed a critical crash on `Fabric` 1.21.11
- Fixed a critical `Quilt` entry point crash
- Fixed an ancient `NeoForge` and IntelliJ IDEA compatibility issue
- Fixed `NeoForge` client shutdown on normal server disconnect
- Fixed FFmpeg extraction on Linux ([#93](https://github.com/arnodoelinger/dreamdisplays/issues/93))
- Fixed incompatibility between the popout window and `Vivecraft`
- Fixed GUI scale handling in the display menu
- Fixed several shader compatibility issues
- Fixed `VulkanMod` compatibility issues
- Fixed strange red and green screen blinking while loading videos
- Fixed quality fallback to 360p when `yt-dlp` fails
- Fixed incorrect waiting behavior for DRM-protected videos
- Fixed Picture-in-Picture mode display size calculation
- Fixed render distance localization
- Fixed locked display abuses
- Fixed the false locked display icon in the display menu
- Fixed temporary focus mute overwriting the user's mute setting
- Fixed unsafe server display cache filenames breaking on some systems
- Fixed invalid display sizes creating broken client textures
- Fixed several display menu edge cases
- Fixed several native frame pipeline edge cases
- Fixed several video resolver edge cases
- Fixed several display rendering edge cases
- Fixed multiple small stability issues

## Server

### Features

- Added support for Minecraft 26.2 `Fabric` servers
- Implemented Minecraft 1.21.11 support for `Fabric` servers
- Added support for the new playback modes
- Added Java 21 support for Minecraft 1.21.11 servers
- Added a new packet protocol v2
- Added fallback support for protocol v1, but v1 is now deprecated and will be removed in the future
- Added `dreamdisplays.local`, `dreamdisplays.synced`, `dreamdisplays.broadcast`, `dreamdisplays.lock`,
  `dreamdisplays.delete.others`, and `dreamdisplays.create.bypass` permissions
- Added more anonymous telemetry data to improve development, compatibility, and stability

### Improvements

- Simplified server-side display storage updates
- Removed the old display validator flow
- Improved server-side handling of display-enabled state updates
- Removed the useless report button in single-player
- Improved Gradle configuration
- Improved server module structure
- Updated dependencies
- Added multiple small server-side cleanups and simplifications

### Fixes

- Fixed `MariaDB` compatibility issue ([#88](https://github.com/arnodoelinger/dreamdisplays/pull/88))
- Fixed sending display enabled packets to clients
- Fixed several `Fabric` server compatibility issues
- Fixed several small server-side stability issues

# 1.7.1 Release

## Client

### Features

- A bit fresher mod icon

### Improvements

- Better version publishing on Modrinth
- Reduce JAR size by ~50%

### Fixes

- Fabric config parsing error
- NeoForge `set_locked` packet error

## Server

### Improvements

- Some code refactoring
- Reduce JAR size by ~50%

### Fixes

- `FabricDisplayData` error when server shutdowns

# 1.7.0 Release

## Highlights

- Support 26.1.2 version and Java 25
- Support `Fabric` servers
- Support YouTube shorts
- Windowed and Picture-in-Picture mode
- Hardware-accelerated `FFmpeg` video decoding
- Show max 72 recommended videos based on the current video instead of 24
- Switch from RGBA to RGB24 for improved rendering performance
- Fix the "You have to look at the display block" error when there is actually display
  ([#79](https://github.com/arnodoelinger/dreamdisplays/issues/79))

## Client

### Features

- Support 26.1.2 version and Java 25
- Support `Fabric` servers
- Support YouTube shorts
- Windowed and Picture-in-Picture mode
- Hardware-accelerated `FFmpeg` video decoding
- Show max 72 recommended videos based on the current video instead of 24

### Improvements

- Switch from RGBA to RGB24 for improved rendering performance
- Videos now stop rendering (but still play) when Minecraft is minimized
- Enhance watchdog logic for low-connection networks and stability
- Enhance YouTube's cache for stability
- Skip restoring saved time if sync is active
- Preserve sync mode when switching videos
- Reduce maximum brightness from 200% to 100%
- Deprecate `/display` command (will be replaced by direct interaction with displays in future versions)
- Add dynamic material messages
- Update dependencies and replace some of them with better alternatives

### Fixes

- Fix cropping at display edges
- Fix mute logic and allow players to mute displays in sync mode
- Fix admins can't delete displays through the menu
- Fix the "You have to look at the display block" error when there is actually display
  ([#79](https://github.com/arnodoelinger/dreamdisplays/issues/79))
- Fix a strange version number in the menu ([#81](https://github.com/arnodoelinger/dreamdisplays/issues/81))
- Fix version semantic versioning parsing for mod updates
- Fix tiled thumbnail rendering in the menu
- Fix texture race crash in some rare cases
- Fix a locked quality bug ([#80](https://github.com/arnodoelinger/dreamdisplays/issues/80))
- Fix seek time overwriting the current playback time
- Fix hanging `yt-dlp` when cookies are unavailable

## Server

### Features

- Support `Fabric` servers
- Follow client's feature of lock / unlock displays
- Deprecate `/display` command (will be replaced by direct interaction with displays in future versions)

### Improvements

- Preserve sync mode when switching videos
- Broadcast synced display state every 2 seconds
- Add dynamic material messages
- Update dependencies and replace some of them with better alternatives

# 1.6.3 Release

## Mod

- Faster YouTube web operations and video loading
- Show max 24 recommended videos based on the current video instead of 12
- Load 3 displays simultaneously instead of 4 to avoid `yt-dlp` overloading
- Don't prefetch suggestions videos to avoid unnecessary `yt-dlp` calls
- Use different browser list for macOS for better compatibility
- Add `yt-dlp` proxy option in config
- Fix critical bug where displays prefetching even far away from the player
- Standardize logs, warnings and errors
- Reformat codebase

## Server

- Standardize logs, warnings and errors
- Reformat codebase

# 1.6.2 Release

## Mod

- Switch from `GStreamer` to `FFmpeg` which is more reliable and performant library for video playback
- Rewrite mod in Kotlin for better maintainability
- Huge mod optimizations and stability improvements
- Reduced CPU / GPU resource usage and improved performance significantly
- Allow seeking to any position on the progress slider
- Add `FFmpeg` automatic HTTP reconnection flags for resilient streaming over unstable networks
- Add watchdog timer that detects stalled `FFmpeg` processes and restarts streams automatically
- Retry on all transient errors (403, 404, 429, 5xx, connection resets, timeouts)
- Add error handling for expired YouTube URLs
- Fix brightness not saving properly
- Fix client null error in window focus handling
- Fix list of available qualities
- Fix `BufferOverflow` in specific edge cases
- Fix some edge cases of audio desynchronization after long playback
- Fix suggestion scroller not showing up when in large menu mode
- Fix language selector ([#73](https://github.com/arnodoelinger/dreamdisplays/issues/73))
- Fix volume reset after leaving active display distance
  ([#76](https://github.com/arnodoelinger/dreamdisplays/issues/76))
- Enhance project structure and code quality in some places

## Server

- Rate-limit sync packet broadcasting to prevent flooding when owner seeks rapidly
- Batch display info packets on player join to prevent client overload on servers with many displays
- Validate sync packet time values to reject out-of-range data

# 1.6.1 Release

## Mod

- Correct suggestion translations
- Fix video playback failing with a 403 Forbidden error when cached YouTube URLs expire – the player now automatically
  invalidates the stale cache entry and re-fetches fresh URLs from `yt-dlp` instead of permanently marking the screen as
  errored
- Reduce format URL cache TTL from 5 hours to 2 hours to avoid serving near-expired YouTube CDN links
- Improve error handling and timeout management in `yt-dlp` process execution

## Server

- No changes

# 1.6.0 Release

## Highlights

- Switch mod channel from Beta to Release
- Support YouTube livestreams (live, première, and regular streams)
- Direct searching and playback of YouTube videos without leaving the game
- Switch to Paper plugin, drop Bukkit and Spigot support
- Progress slider with seeking support
- Single unified pipeline for all content (merged video + audio)
- Rewrite seek and quality-change to use a single reliable pipeline rebuild
- Improved video quality and format detection

## Mod

- Switch mod channel from Beta to Release
- Support YouTube livestreams (live, première, and regular streams)
- Direct searching and playback of YouTube videos without leaving the game
- Suggested videos based on current video
- Progress slider with seeking support
- Mute and unmute buttons
- Improved display configuration UI
- Better UI icons in configuration
- Improved video quality and format detection
- Faster video loading and seeking with improved buffering and caching
- Rewrite seek and quality-change to use a single reliable pipeline rebuild
- Single unified pipeline for all content (merged video + audio)
- Better synchronization for video playback
- Video metadata caching system
- Some stability improvements
- Various optimizations and some small bug fixes
- Update dependencies

## Server

- Switch to Paper plugin
- Drop Bukkit and Spigot support
- Inform player about a display if they don't have the mod installed when they try to touch it
- Various optimizations and some small bug fixes

# 1.5.0 Release

## Highlights

- Switch YouTube playback to `yt-dlp`
- Improve video playback stability and reduce some lags
- Improve seeking, synchronization and buffering behavior
- Better detection of system GStreamer library path on macOS and Linux

## Mod

- Switch YouTube playback to `yt-dlp`
- Improve video playback stability and reduce some lags
- Improve seeking, synchronization and buffering behavior
- Improve video quality detection
- Better detection of system GStreamer library path on macOS and Linux
- Update Gradle to 9.4.0

## Server

- No changes

# 1.4.4 Release

## Mod

- Add Spanish, French and Italian translations

## Server

- Add `/display info` command for quick display information
- Add `/display list` filters (`mine`, `world <name>`, `owner <name>`, `sync`)
- Add translation for `/display list` command
- Improve `/display video` error feedback (separate invalid URL/not owner/wrong target block)
- Add total value output to `/display stats`
- Add admin target mode for `/display on|off <player>`
- Improve `/display reload` output with what was reloaded

# 1.4.3 Release

## Mod

- Update concurrency settings in build workflow
- Update dependencies
- Improve media player initialization handling and quality parsing
- Use thread-safe `ConcurrentHashMap` for display management
- Improved display sync stability

## Server

- Improved `/display video` URL parsing: now accepts direct video IDs and more YouTube link formats
  (watch/shorts/embed/live/youtu.be).
- Add paginated display listing with improved formatting
- Improved tab-completion: now it's case-insensitive
- Language suggestions for `/display video` when typing language parameter
- Add permission and validation checks for display deletion
- Better config mapping
- Improved display sync stability
- Player-only `/display` subcommands now return a clear console message instead of failing silently
- Fixed scheduler timing mismatch between Bukkit and Folia

# 1.4.2 Release

## Mod

- Update dependencies
- Fix remaining displays when world resets
- Fix floating displays without base material
- Remove unnecessary warnings and logs

## Server

- Fix remaining displays when world resets
- Fix floating displays without base material
- Handle failed config gracefully
- Remove unnecessary warnings and logs

# 1.4.1 Release

## Mod

- Fix releasing snapshots when pull requesting
- Add Kolyakot33 as a contributor
- Cleanup codebase

## Server

- Fix Bukkit/Spigot server support
- Fix selection visualizer for Folia servers
- Temporary disabled mod detection for Folia servers due to Folia scheduler problems
- Fix releasing snapshots when pull requesting
- Add Kolyakot33 as a contributor

# 1.4.0 Release

## Highlights

- Support Quilt
- Fix display directions not being created properly in some cases

## Mod

- Support Quilt
- Update dependencies
- Improve building workflow
- Cleanup codebase

## Server

- Fix display directions not being created properly in some cases
- Cleanup codebase

# 1.3.2 Release

## Mod

- Fix display deletion not working properly

## Server

- No changes

# 1.3.1 Release

## Mod

- Fix displays disappearing permanently when player walks out of render distance
- Displays now load immediately when entering render distance
- Fewer logs
- Updated dependencies

## Server

- Detect snapshot versions correctly

# 1.3.0 Release

## Highlights

- We've created a [Discord server](https://discord.gg/uwMMZ2KWk6)!
- Video brightness control
- Change maximum of render distance to 128 blocks ([#59](https://github.com/arnodoelinger/dreamdisplays/issues/59))
- Change maximum volume to 200% ([#60](https://github.com/arnodoelinger/dreamdisplays/issues/60))
- Support CurseForge releases
- Smoother video playback and some optimizations

## Mod

- We've created [Discord server](https://discord.gg/uwMMZ2KWk6)!
- Smoother video playback and some optimizations
- Video brightness control
- Store paused state of display
- Change maximum of render distance to 128 blocks ([#59](https://github.com/arnodoelinger/dreamdisplays/issues/59))
- Change maximum volume to 200% ([#60](https://github.com/arnodoelinger/dreamdisplays/issues/60))
- Fix playing videos after changing quality
- Support CurseForge releases
- Documentation in codebase of the mod

## Server

- Refactors and small improvements
- Documentation in codebase of the plugin
- Improve update logic and fix ignoring mod versions ([#63](https://github.com/arnodoelinger/dreamdisplays/issues/63))

# 1.2.0 Release

## Highlights

- New, refreshed logo
- All messages from plugin are in client's language now
- New languages: Belarusian, Czech, German and Hebrew for plugin messages
- Add `/display help` and `/display stats` commands
- Fix an issue when after re-enabling displays they don't load until relog

## Mod

- New, refreshed logo
- All messages from plugin are in client's language now
- Add missing messages for some commands
- Remove client command `/displays` and move its functionality to plugin's `/display` command
- Improve README and wiki
- Show report button only if server has configured webhook URL
- Fix an issue when after re-enabling displays they don't load until relog

## Server

- New languages: Belarusian, Czech, German and Hebrew for plugin messages
- Improve permissions handling for `/display create` and `/display video`
- Add permission message when player lacks permission
- Improve `/display list` command output
- Add `/display help` and `/display stats` commands
- Add links to some messages
- Fix reporting message not showing correctly
- Fix wrong command usage message logic

# 1.1.3 Release

## Mod

- Fix sync packet registration issues
- Fix video playback time saving for non-synced displays
- Fix texture errors when changing video quality
- Fix NeoForge screen loading on server join

## Server

- No changes

# 1.1.2 Release

## Mod

- Fix missing translations
- Fix snapshot version detection as stable
- Better releases system of mod
- Update mappings

## Server

- Add message when client doesn't have the mod installed
- Better releases system of mod

# 1.1.1 Release

## Mod

- Fix display desynchronization with server and client
- A bit improved screen rendering
- Less logging
- Code cleanup

## Server

- Fix display desynchronization with server and client

# 1.1.0 Release

## Highlights

- Support 1.21.11 version
- Support NeoForge
- Huge reduction of CPU usage, more stable and optimized
- Store all displays from the servers
- Support more YouTube links
- Switched to Mojang mappings
- Plugin rewritten in Kotlin
- bStats

## Mod

- Support 1.21.11 version
- Support NeoForge
- Huge reduction of CPU usage, more stable and optimized
- Store all displays from the servers
- Support more YouTube links
- Don’t mute displays on alt-tab by default
- Better volume UI
- Switched to Mojang mappings
- Improved overall code quality
- Enhanced logging
- Improved wiki

## Server

- Fixed repeated update notifications when switching dimensions
- Refined, new configuration
- Enhanced particle effects for selections
- Created messages for empty report, display deletion, etc.
- Separated update logic between mod and plugin
- Plugin rewritten in Kotlin
- Improved overall code quality
- Corrected premium permission name
- Removed hourly update notifications from the console
- bStats

# 1.0.8 Release

## Mod

- Expanded max quality from 1080p to 4K
- Tips for removing and reporting display
- Warn player when switching to 1080p+

## Server

- Support Spigot and Bukkit servers
- New commands: /display list and /display reload
- More languages for plugin configuration
- .toml format for configuration files

# 1.0.7 Release

## Mod

- Discontinue FrogDisplays channel support

## Server

- Folia support
- Better comments in plugin configuration
- Discontinue FrogDisplays channel support

# 1.0.6 Release

## Mod

- Added Hebrew, Czech and Belarussian languages support
- Disabled volume relativity to Minecraft's volume
- Vanilla language system
- Improved volume configuration options
- Default video quality is now 720p instead of 480p
- Fixed GStreamer dead link

## Server

- Bump version

# 1.0.5 Release

## Mod

- Added multi-language support for Russian, Ukrainian, Polish and German

## Server

- Bump version

# 1.0.4 Release

## Mod

- Release channel is now Beta for Fabric
- Project is now pen-source with LGPL-3.0 license
- English is now the default language instead of Russian
- New documentation with proper project information
- Cleaned up redundant code and improved code quality
- Added support for old mod versions
- Added mod information
- New icon

## Server

- Release channel is now Release
- English as the default language
- New configuration
- New mod name Dream Displays
- Added support for old mod clients
- Added plugin information

# 1.0.3 Release

## Mod

- Ignore GStreamer library if macOS

## Server

- First public version

# 1.0.2 Release

## Mod

- Added other languages for videos

## Server

- Bump version (not public)

# 1.0.1 Release

## Mod

- Fix client crash

## Server

- Bump version (not public)

# 1.0.0 Release

## Highlights

- First version

## Mod

- First version

## Server

- First version (not public)
