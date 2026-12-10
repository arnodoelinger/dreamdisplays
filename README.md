# Dream Displays 2.0

> **Fabric-only, work in progress.** This fork currently targets **Fabric** exclusively — Paper,
> Folia, Forge, and NeoForge builds from the original project are not part of this rework (yet, if
> ever). Expect rough edges; this is an active rework, not a finished release.

| | |
|---|---|
| **Supported Minecraft version** | `1.21.11` |
| **Required loader** | Fabric Loader `>= 0.19` |
| **Required dependency** | Fabric API |
| **Java** | `21+` |

(Pulled directly from this repo's `versions.json` active entry and `fabric.mod.json`.)

## Attribution & ownership

**Dream Displays** — the mod itself, its concept, its base architecture, its branding, and its
community — was created by **[arnodoelinger](https://github.com/arnodoelinger/dreamdisplays)**.
Original in-game renders/screenshots, where any remain in this repo, are credited to
**@WHYSUMI**.

This repository, **[ArtelTroyard/dreamdisplays-2.0](https://github.com/ArtelTroyard/dreamdisplays-2.0)**,
is a **fork**. Only the **2.0 code rework** found here — the new features, UI, and commands
described below — is the work of **ArtelTroyard**. Everything else belongs to arnodoelinger and
the original Dream Displays project and contributors.

The original creator's own links, for the original mod (**please do not report bugs from this
fork in any of these — they belong to the original project, not this rework**):

- Discord: https://discord.com/invite/uwMMZ2KWk6
- Modrinth: https://modrinth.com/plugin/dreamdisplays
- CurseForge: https://www.curseforge.com/minecraft/mc-mods/dreamdisplays
- Ko-fi: https://ko-fi.com/arnodoelinger

If you hit a problem with this 2.0 fork specifically, please open an issue on
[ArtelTroyard/dreamdisplays-2.0](https://github.com/ArtelTroyard/dreamdisplays-2.0/issues) instead.

## What Dream Displays does

Place a display block, point it at a wall or in the air, and stream a video onto it for everyone
nearby to watch together — with selectable playback quality (auto, or a fixed resolution) and,
for YouTube, a chosen audio language track.

| Source | What's supported |
|---|---|
| YouTube | Videos and livestreams, with audio-language selection |
| Twitch | Channels, VODs, and clips |
| Kick | Channels and VODs |
| Bilibili | Videos, live rooms, and `b23.tv` short links |
| Vimeo | Videos |
| Direct links | Raw video files or streaming manifests, including recognized Google Drive, Dropbox, and Imgur (`.gifv`) share links |
| Anything else | Passed to the extractor chain as a best-effort fallback |

(Verified against `MediaPlatform.kt` and `CustomMediaUrls.kt` — this part is unchanged from the
original mod, not something this fork added.)

## What's new in 2.0

At a glance, against the original mod:

| Area | Original Dream Displays | This 2.0 rework |
|---|---|---|
| Settings menu | Single flat list of rows | Tabbed (Playback / Access & sync / Advanced), with a live search box and hover tooltips |
| Playback | One video at a time, set-and-replace | Per-display "Up Next" queue, with a play-now-or-queue picker |
| Looping | No loop control | Loop toggle, off by default, auto-locked during live streams |
| Multi-screen setups | Each display is standalone | Sync Groups link adjacent displays so playback mirrors across them |
| Server administration | Must stand at a display to manage it | Server-wide Admin screen (`/display admin`) to view/power/loop/delete any display remotely |
| Access control | Owner, region members, or locked | Adds a Server Staff tier for moderation that the owner can't override |
| Audio | Tied to render distance | Independent per-display audio range |
| On/off | No concept of "off" short of deleting | Powered switch that pauses without losing playback position |

The sections below go into each of these in more detail.

### Redesigned settings UI
A tabbed per-display settings menu (**Playback**, **Access & sync**, **Advanced**), a live search
box that filters settings rows as you type, instant world updates as you change a setting, and
hover tooltips on every row explaining what it does.

![Settings Menu](docs/images/settings-menu.png)

### Media queue & playback controls
- **Up Next queue** — queue videos to play after the current one, per display.
- **Play now / Add to queue picker** — choosing a new video asks whether to play it immediately or
  queue it behind what's already playing.
- **Loop toggle** — replays a display's video from the start instead of stopping at the end.
  Defaults to **off** for new displays, and is automatically locked (forced off, non-editable)
  while a display is playing a live stream.
- **Powered switch** — turns a display on or off without losing its place in the video.
- **Per-display audio range** — sets the max distance in blocks a display's audio can be heard at,
  independently of its visual render distance.

### Sync Groups
Link two **physically adjacent** displays — touching, or separated by a single wall block — into a
Sync Group. Playback, seeking, video changes, and the video queue all mirror across both screens,
while each display keeps its own independent audio range, loop state, and access rules.

### Access & permissions
A new **Server Staff** access tier joins the existing access modes:

| Access mode | Who can control the display |
|---|---|
| Display Owner/Creator | Whoever placed the display can always manage it (except under Server Staff mode — see below) |
| Region members | Anyone who is a member (or owner) of the WorldGuard region the display stands in |
| Locked | Only the display's owner and server admins |
| Server Staff | Only players holding server-staff permission — **deliberately excludes the owner**, so staff can moderate a display even if its owner is unreachable or uncooperative. Once set, only staff can turn it back off. |

### Server-wide Admin Control Panel (`/display admin`)
An operator-only GUI listing every display on the server at a glance — world, coordinates, owner,
playback mode, Sync Group link status, and URL — with per-row controls to power on/off, toggle
loop, or delete any display remotely, plus a mass enable/disable-all action, all without needing to
stand next to the display.

![Admin Panel](docs/images/admin-panel.png)

## Commands

All commands live under `/display`. `this` targets the display you're looking at; `<id>` targets
one by name or remote id (verified against `VanillaCommandTree.kt`).

| Command | Arguments | What it does |
|---|---|---|
| `/display create` | — | Create a new display where you're looking |
| `/display video` | `this\|<id> <url> [lang]` | Set the video (and optional language) for a display |
| `/display name` | `this\|<id> [name]` | Give a display a space-free alias usable as its id |
| `/display info` | `this\|<id>` | Show details of a display |
| `/display delete` | `this\|<id>` | Delete a display |
| `/display list` | `[filter] [value] [page]` | List all displays, optionally filtered by `mine`, `sync`, `world`, or `owner` |
| `/display loop` | `this\|<id> [on\|off]` | Toggle whether a display replays from the start |
| `/display power` | `this\|<id> [on\|off]` | Turn a display itself on or off |
| `/display audiorange` | `this\|<id> [blocks\|auto]` | Set the max distance a display's audio can be heard at |
| `/display link` | `this\|<id> <other>` | Link two adjacent displays into a Sync Group |
| `/display unlink` | `this\|<id>` | Unlink a display from its Sync Group |
| `/display queue` | `this\|<id> add\|remove\|clear\|skip\|list [...]` | Manage a display's video queue |
| `/display schedule` | `this\|<id> play\|pause\|cancel [time]` | Schedule a play/pause for later |
| `/display fullscreen start` | `id\|url [flags]` | Force a fullscreen broadcast to players |
| `/display fullscreen stop` | `<id>` | Stop a running fullscreen broadcast |
| `/display fullscreen list` | — | List active fullscreen broadcasts |
| `/display on` / `/display off` | `[player]` | Enable/disable displays for yourself or a target player |
| `/display admin` | — | Open the server-wide Admin screen (operators only) |
| `/display stats` | — | Show mod usage statistics |
| `/display reload` | — | Reload the configuration |
| `/display help` | — | Show the in-game command list |

## Permissions

Node strings and fallbacks come straight from `ServerConfigModel.kt`'s `PermissionsSection` and
each command branch's `requires { permitted(...) }` call in `VanillaCommandTree.kt`. "Fallback"
is what applies when no permissions plugin (e.g. LuckPerms) is installed, or the node is undefined.

| Command | Permission node | Fallback without a perms plugin |
|---|---|---|
| `create` | `dreamdisplays.create` | Everyone |
| `video` | `dreamdisplays.video` | Everyone |
| `name` | `dreamdisplays.name` | Everyone |
| `info` | `dreamdisplays.info` | Everyone |
| `delete` (own display) | `dreamdisplays.delete` | Everyone |
| `delete` (anyone's display) | `dreamdisplays.delete.others` | Operator |
| `list` | `dreamdisplays.list` | Operator |
| `loop` | `dreamdisplays.lock` | Everyone |
| `power` | `dreamdisplays.lock` | Everyone |
| `audiorange` | `dreamdisplays.lock` | Everyone |
| `link` / `unlink` | `dreamdisplays.lock` | Everyone |
| `queue` | `dreamdisplays.video` | Everyone |
| `schedule` | `dreamdisplays.schedule` | Everyone |
| `fullscreen start` | `dreamdisplays.fullscreen.start` | Operator |
| `fullscreen stop` | `dreamdisplays.fullscreen.stop` | Operator |
| `fullscreen list` | `dreamdisplays.fullscreen.list` | Operator |
| `fullscreen` (network-wide flag) | `dreamdisplays.fullscreen.network` | Operator |
| `on` / `off` (self) | — | Everyone |
| `on` / `off` (targeting another player) | `dreamdisplays.toggle.others` | Operator |
| `admin` | `dreamdisplays.delete.others` | Operator |
| `stats` | `dreamdisplays.stats` | Operator |
| `reload` | `dreamdisplays.reload` | Operator |
| `help` | `dreamdisplays.help` | Everyone |

## License

LGPL-3.0, same as the original Dream Displays project — see `LICENSE`.
