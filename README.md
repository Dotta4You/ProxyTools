# ProxyTools – The All-in-One Proxy Plugin 🛠️

ProxyTools bundles the everyday tools of a Minecraft network into one lightweight plugin for **BungeeCord** and **Velocity**: MOTD, maintenance mode, hub, private messages, team chat and more. One jar and every module can be switched off.

---

## 🚀 Features

- **Custom MOTD:** Several MOTDs with colors, hex, gradients and rainbow text, hover text, custom server icon
- **Maintenance Mode:** Timer, scheduling, own MOTD, UUID whitelist, survives restarts
- **Hub Command:** `/hub` sends players to the first lobby or the one with the fewest players
- **Private Messages:** `/msg`, `/reply`, `/ignore`, `/msgtoggle` and staff-only `/socialspy`
- **Team Chat:** Network-wide staff chat with join/leave alerts
- **Broadcast & Announcements:** Manual `/broadcast` or automatic chat messages
- **Slot Reservation:** Own player limit with reserved slots for "VIPs"
- **Remember Last Server:** Players rejoin where they left off
- **Own Info Commands:** Create `/discord`, `/vote` & co. directly in the config
- **Server Shortcuts:** Create `/survival`, `/sb` & co. that connect to a server (or the emptiest of several)
- **Network Tools:** `/find`, `/seen`, `/send` and `/glist` for staff, the same on BungeeCord and Velocity
- **Proxy Vanish:** Hide staff in `/glist`, `/find`, `/seen`, `/msg` and the team alerts
- **Welcome Message:** Chat message, title and action bar when a player joins, with a separate one for first joins
- **Discord Webhook:** Maintenance changes and new versions are posted to a Discord channel
- **Developer API:** Other plugins can read and control maintenance, vanish and last seen
- **Multi-Language Support:** English and German built in, but you can add your own

---

## 🎮 Commands

- `/maintenance on [duration] [reason]` – Enable maintenance, optionally timed and with a reason
- `/maintenance off` – Disable maintenance
- `/maintenance schedule <delay> <duration> [reason]` – Schedule a maintenance window (`cancel` aborts it)
- `/maintenance status` – Show the current state
- `/maintenance whitelist <add|remove|list> [player|uuid]` – Manage the whitelist
- `/hub` *(aliases `/lobby`, `/l`)* – Go to a lobby
- `/msg <player> <message>` *(aliases `/tell`, `/w`, `/whisper`, `/m`)*, `/reply <message>` *(alias `/r`)* – Private messages
- `/ignore <player|list>` – Ignore a player
- `/msgtoggle` *(alias `/togglemsg`)* – Stop all private messages
- `/socialspy [on|off]` *(alias `/spy`)* – See other players' private messages
- `/teamchat <message>` *(alias `/tc`)* – Write to the team chat
- `/find <player>` – Show the server a player is on
- `/seen <player>` – Show how long a player is online or how long ago they were last seen
- `/send <player|all|current|server:name> <server>` – Move players to a server
- `/glist [all|server]` – Online players per server, with names for `all` or one server
- `/pvanish [on|off]` *(alias `/proxyvanish`)* – Hide yourself on the proxy
- `/broadcast <message>` *(alias `/bc`)* – Message the whole network
- `/proxytools [info|motd|update|reload]` *(alias `/pt`)* – Version info, MOTD preview, update check, reload

Durations look like `10m`, `1h30m` or `45s`.

`/find`, `/send` and `/glist` replace commands of the same name that the proxy brings along (BungeeCord has all three). The ProxyTools versions work the same on both proxies, respect vanish, use the permissions below and complete players and servers with Tab. Own shortcut commands are defined in the `server-commands` section of the config.

---

## 🔐 Permissions

| Permission | Description |
|------------|-------------|
| `proxytools.maintenance` | Use `/maintenance` |
| `proxytools.maintenance.status` | View the maintenance status only |
| `proxytools.maintenance.whitelist` | Manage the maintenance whitelist |
| `proxytools.maintenance.bypass` | Join during maintenance |
| `proxytools.broadcast` | Use `/broadcast` |
| `proxytools.teamchat` | Use and read the team chat, see team alerts |
| `proxytools.socialspy` | Use `/socialspy` |
| `proxytools.msg.bypass` | Private messages get through ignore and message switch |
| `proxytools.find` | Use `/find` |
| `proxytools.seen` | Use `/seen` |
| `proxytools.send` | Use `/send` |
| `proxytools.list` | Use `/glist` |
| `proxytools.vanish` | Use `/pvanish` and stay hidden |
| `proxytools.vanish.see` | See hidden players |
| `proxytools.slots.reserved` | Use the reserved slots |
| `proxytools.slots.bypass` | Always join, even when the network is full |
| `proxytools.motd` | Use `/proxytools motd` |
| `proxytools.update` | Use `/proxytools update` and get told about new versions when joining |
| `proxytools.reload` | Use `/proxytools reload` |

`/hub`, `/msg`, `/reply`, `/ignore`, `/msgtoggle` and `/proxytools info` need no permission.

---

## 📥 Installation

**Requirements:** BungeeCord (or Waterfall) API 1.21+ or Velocity 3.4+, Java 17+

1. Put the jar into the `plugins` folder of your **proxy** (not a backend server)
2. Restart the proxy
3. Edit the config files in `plugins/ProxyTools/` and run `/proxytools reload`

**Config files:** `config.yml` holds the general settings (language, statistics, update checker, storage). Everything else is in `modules/`: `motd.yml` (server list, normal and maintenance), `network.yml` (maintenance, slots, hub, last server, server commands), `chat.yml` (private messages, team chat, announcements, info commands), `welcome.yml` (seen data and welcome message) and `discord-webhook.yml`. A deleted file is created again with its defaults.

**Server icon:** Put a 64×64 PNG named `default.png` (and optionally `maintenance.png`) into `plugins/ProxyTools/icons/`.

**BungeeCord + slot reservation:** Set `player_limit: -1` in BungeeCord's own `config.yml`, otherwise BungeeCord kicks players before ProxyTools can let admins through.

---

## 🗄️ Storage

Last server, ignore lists, the message switch, the vanish state and the last-seen data (name, time and server) are stored in:

| `storage.type` | Use it for |
|----------------|------------|
| `yaml` | A single proxy, no setup |
| `h2` | A single proxy with many players, no database server needed |

An existing `players.yml` is imported into H2 once when you switch. If the H2 file can't be opened, the plugin falls back to the YAML file and keeps working. Maintenance state and whitelist are always kept in two small YAML files (`data/maintenance.yml` and `data/whitelist.yml`).

---

## 💬 Support

- **Support & Issues:** [GitHub Issues](https://github.com/Dotta4You/ProxyTools/issues)
- **Ideas & Suggestions:** [GitHub Discussions](https://github.com/Dotta4You/ProxyTools/discussions/categories/ideas)

---

## 👻 Proxy vanish

`/pvanish` hides a player (with `proxytools.vanish`) wherever ProxyTools shows players: `/glist`, `/find`, `/seen`, `/msg`, `/ignore`, `/send` and Tab completion. Team members see it as leaving and joining, and a hidden player joins silently. Players with `proxytools.vanish.see` still see everybody. The state survives restarts and a hidden player is reminded when they join.

The proxy can't change what the backend servers send, so the tab list, chat and the world still show the player there. Use a vanish plugin on the backend as well if you need that.

---

## 🙋 Welcome message

Set `welcome.enabled: true` and fill `welcome.join` (every join) and `welcome.first-join` (only players who were never on the network, needs `seen.enabled`) with `message`, `title`, `subtitle` and `actionbar`. `%player%` and `%online%` work. The text is sent after `welcome.delay-seconds` so the client has already switched to the server. A part left empty is skipped.

---

## 💬 Discord webhook

Set `discord-webhook.enabled: true` and `discord-webhook.url` to a webhook link of your channel (`https://discord.com/api/webhooks/...`). `discord-webhook.events` picks what is posted: `maintenance` (on, off, timer, schedule) and `update` (new version). Mentions in the posted text never ping anybody, and the link is never written to the log. Keep the link secret.

---

## 🧩 API for developers

Other plugins can use ProxyTools without any extra setup. Add the jar as a `compileOnly` dependency and call:

```java
ProxyToolsApi api = ProxyToolsProvider.get(); // throws if ProxyTools is not enabled, see ProxyToolsProvider.isLoaded()
api.enableMaintenanceFor(30 * 60 * 1000L, "Update");
boolean hidden = api.isVanished(playerId);
long lastSeen = api.getLastSeenMillis(playerId); // -1 if unknown
```

The API covers maintenance (state, timer, whitelist), `broadcast`, `isIgnoring`, `isVanished` and `getLastSeenMillis`. Declare ProxyTools as a dependency (`depends: [ProxyTools]` in the `bungee.yml`, or a dependency in your Velocity plugin) so it loads after ProxyTools.

---

## 🔔 Update checker

The plugin checks the [GitHub releases](https://github.com/Dotta4You/ProxyTools/releases) for a newer version when it starts and every 12 hours after that. A new version is announced once in the console. Players with `proxytools.update` get a clickable message a moment after joining, and joining also refreshes a check that is older than an hour. `/proxytools update` checks right away. Nothing is downloaded or installed, and only the version number is read. Set `update-checker.enabled: false` in the `config.yml` to turn it off.

---

## 📊 Metrics

- Uses **bStats** for anonymous usage statistics ([BungeeCord](https://bstats.org/plugin/bungeecord/ProxyTools/34376) · [Velocity](https://bstats.org/plugin/velocity/ProxyTools/34377)). Turn it off with `bstats: false` in the `config.yml` or globally in `plugins/bStats/config.yml`. Besides language, storage and the maintenance state, only the names of the switched-on modules are sent (chart `enabled_modules`).

The MOTD supports `%online%`, `%max%`, `%online_<server>%`, `%countdown%` (rest of a maintenance timer), `%starts_in%` (time until a scheduled maintenance) and `%reason%`. `motd.version-text` replaces the version shown in the server list.

---

✨ Made with ❤️ by **Dötchen**
