# crafti.link

[![minecraft](https://img.shields.io/badge/minecraft-1.8.9-62B47A)]()
[![loader](https://img.shields.io/badge/loader-Forge-1E6091)]()
[![language](https://img.shields.io/badge/language-Java%208-007396?logo=java&logoColor=white)]()
[![optifine](https://img.shields.io/badge/optifine-optional-FF8C42)]()
[![license](https://img.shields.io/badge/license-MIT-green)](./LICENSE)

In-game side of [crafti.ink](https://crafti.ink) : a live overlay editor that runs in your browser.
This mod opens a local WebSocket, the editor connects to it, and whatever you change on the web side shows up in Minecraft right away.

---

## `🎨` | What it does

- sends any item data straight to the editor
- pushes live texture / model / OptiFine CIT changes straight to the GPU

---

## `🔌` | How it works

```
[ crafti.ink editor (browser) ]  <──WebSocket──>  [ mod @ 127.0.0.1:26042 ]
                                                           │
                                                           ▼
                                                 resourcepacks/crafti.link/
                                               + live GPU texture swaps
                                               + live OptiFine CIT rule injection
```

The WebSocket is local-only (`127.0.0.1`). The editor sends JSON messages
(`push_files`, `push_texture_pixels`, `push_cit_rule`, `push_model_transform`…)
and the mod applies them on the Minecraft client thread.

---

## `📦` | Install

* Grab the latest `crafti.link.jar` from [Releases](https://github.com/craftidotink/crafti.link/releases).
* Grab an Optifine 1.8.9 jar file from [here](https://optifine.net/adloadx?f=OptiFine_1.8.9_HD_U_L5.jar).
* Drop them in `.minecraft/mods/`.
* Launch MC on a Forge 1.8.9 profile.
* Open [crafti.ink](https://crafti.ink) in a browser.
* Middle-click on items in game to send them to the editor.
* Edit the item and watch live updates directly in your game.

The mod checks GitHub for a newer release on startup and stages the update itself.

---

## `✨` | Features

- **Item share** — middle-click any item slot to send its NBT to the editor
- **Live texture swap** — PNG and a raw-RGBA fast path for colour drags
- **Live OptiFine CIT** — edit `.properties` without a pack reload, rules swap in place
- **Live model transforms** — move / rotate / scale items without rebaking the model
- **Focus-pause off** — no more auto-pause when you alt-tab to the editor
- **Auto-update** — polls GitHub releases, swaps the jar on next launch

---

## `📋` | Requirements

| | |
|--|--|
| Minecraft | 1.8.9 |
| Mod loader | Forge `11.15.1.2318` or later |
| Java | 8 |
| OptiFine | only needed for CIT features |

---

## `🛠️` | Build from source

```shell
git clone https://github.com/craftidotink/crafti.link.git
cd crafti.link
./gradlew build --no-daemon
# output → build/libs/crafti.link.jar
```

---

## `📄` | License

MIT. See [LICENSE](./LICENSE).

The editor it talks to ([crafti.ink](https://crafti.ink)) is a separate project and is **not** open-source : only this mod is.
