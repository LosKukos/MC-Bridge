<div align="center">

<img src="docs/banner.svg" alt="MC-Bridge: Fabric mods on NeoForge, Minecraft 26.3" width="100%">

![Minecraft](https://img.shields.io/badge/Minecraft-26.3-62B47A?style=for-the-badge)
![NeoForge](https://img.shields.io/badge/NeoForge-26.3.0.119-F16436?style=for-the-badge)
![Java](https://img.shields.io/badge/Java-25-007396?style=for-the-badge&logo=openjdk&logoColor=white)
![Side](https://img.shields.io/badge/Side-client%20%2B%20server-5865F2?style=for-the-badge)
![Status](https://img.shields.io/badge/status-experimental-yellow?style=for-the-badge)

[![Build](https://github.com/LosKukos/MC-Bridge/actions/workflows/build.yml/badge.svg)](https://github.com/LosKukos/MC-Bridge/actions/workflows/build.yml)
[![Client test](https://github.com/LosKukos/MC-Bridge/actions/workflows/client.yml/badge.svg)](https://github.com/LosKukos/MC-Bridge/actions/workflows/client.yml)

**[Quick start](#-quick-start)** · **[Screenshots](#-screenshots)** · **[Tested mods](#-tested-mods)** · **[Troubleshooting](#-troubleshooting)** · **[How it works](#-how-it-works)** · **[FAQ](#-faq)**

</div>

---

**MC-Bridge** is an unofficial port of [Sinytra Connector](https://github.com/Sinytra/Connector) to **Minecraft 26.3**. It lets you run Fabric mods on NeoForge, next to your regular NeoForge mods.

## ✨ Features

- 🧩 **General purpose** – a translation layer, not a set of per-mod hacks
- 🖥️ **Client and dedicated server** – both are tested on every change
- 📦 **Three jars** – drop them into `mods/` and you are done
- 🤖 **Automated builds** – GitHub Actions builds the jars and commits them to [`bridge/`](bridge)
- 🎮 **In-game smoke test** – a headless client joins a server and uses modded blocks

## 📸 Screenshots

Taken automatically by the client test: Farmer's Delight Refabricated with Hands-On Delight on NeoForge.

| In the world | On the cutting board | Chopped |
|:---:|:---:|:---:|
| <img src="docs/world.jpg" alt="Modded blocks placed in the world" width="280"> | <img src="docs/board.jpg" alt="Porkchop on a cutting board with a knife" width="280"> | <img src="docs/chopped.jpg" alt="Empty cutting board after chopping" width="280"> |

## 🚀 Quick start

The steps are the same for the **client and the server**.

**1.** Install **NeoForge 26.3.0.119**.

**2.** Download all three jars from [`bridge/`](bridge) into `mods/`:

| File | Purpose |
|---|---|
| `connector-…-full.jar` | Translates Fabric mods for NeoForge |
| `launchpad-…-full.jar` | Loads Fabric mods |
| `forgified-fabric-api-….jar` | Replaces Fabric API |

**3.** Add your mods, including their dependencies.

```
mods/
├── connector-…-full.jar
├── launchpad-…-full.jar
├── forgified-fabric-api-….jar
├── your-fabric-mod.jar
└── your-neoforge-mod.jar
```

> [!IMPORTANT]
> **Do not install Fabric API.** The bridge already includes it.

> [!TIP]
> If a mod has a native NeoForge build, use that one.

### Updating

Replace all three jars, then delete `.cache/connector` in your game or server directory. Otherwise previously translated mods may be reused.

## ✅ Tested mods

| Mod | Version | Loader | Server | Client |
|---|---|---|:---:|:---:|
| Farmer's Delight Refabricated | 3.6.31 | Fabric | ✅ | ✅ |
| Hands-On Delight | 1.9.0 | Fabric | ✅ | ✅ |
| Hands-On Vanilla | 1.4.0 | NeoForge | ✅ | ✅ |
| Diegesis *(dependency)* | 1.0.0-beta.26 | NeoForge | ✅ | ✅ |

**Covered by the tests:** server startup, joining from a client, placing Farmer's Delight blocks, chopping on the cutting board.

**Not covered:** cooking in the pot or skillet, long play sessions, real GPU hardware (the test client renders in software).

## ⚠️ Known limitations

- **Not every Fabric mod will work.** Mods that patch deep into the game can clash with NeoForge's own patches. For example, the Fabric build of Lithium crashes.
- The bundled Fabric API corresponds to **0.162.0**. The minimum version check is disabled, so a mod that needs a newer API will load but may crash.

## 🔧 Troubleshooting

<details>
<summary><b>"Found 1 incompatible Fabric mod"</b></summary>

Parts of that mod cannot be hooked into NeoForge. You can turn the check off with `enableMixinSafeguard` in `config/connector.json`, but the affected features may not work. Details are in `.cache/connector/patch_audit.txt`.
</details>

<details>
<summary><b>Crash after updating the bridge jars</b></summary>

Delete `.cache/connector` and start the game again.
</details>

<details>
<summary><b>A mod says a dependency is missing</b></summary>

Dependencies are not downloaded automatically. Add them to `mods/`, preferring NeoForge builds. Fabric API is the one exception.
</details>

<details>
<summary><b>Any other crash</b></summary>

Keep `logs/latest.log` and the crash report from `crash-reports/`, and attach both when reporting it.
</details>

## ⚙️ How it works

```mermaid
flowchart LR
    M[Fabric mod] --> L[Launchpad<br/>loads it]
    L --> C[Connector<br/>translates it]
    C --> N[NeoForge 26.3]
    F[Forgified Fabric API] --> N
```

The jars are built from upstream sources with the changes kept in this repository:

| Project | Upstream | Changes |
|---|---|---|
| Connector | [Sinytra/Connector](https://github.com/Sinytra/Connector) `26.2.x` | [`connector.patch`](patches/connector.patch), [`PatchAdapter.java`](scripts/PatchAdapter.java) |
| Launchpad | [Sinytra/Launchpad](https://github.com/Sinytra/Launchpad) `26.2.x` | [`launchpad.patch`](patches/launchpad.patch) |
| Forgified Fabric API | [BluSpring/ForgifiedFabricAPI](https://github.com/BluSpring/ForgifiedFabricAPI) `26.3` | [`ffapi.patch`](patches/ffapi.patch) |

## 🛠️ Building and testing

Everything runs in GitHub Actions, so no local setup is needed.

| Workflow | What it does |
|---|---|
| [`build.yml`](.github/workflows/build.yml) | Builds the jars, boots a test server, saves the jars to `bridge/` |
| [`client.yml`](.github/workflows/client.yml) | Starts a headless client, joins a server, takes screenshots |

**To test your own mods**, add their Modrinth slugs to [`mods.txt`](mods.txt) and push. The server boots with them and the client test follows. Required dependencies are pulled in automatically.

### Repository layout

```
.
├── .github/workflows/   build and client test
├── bridge/              ready-to-use jars
├── cat-picnic/          Cat Picnic, a separate native NeoForge mod (no bridge needed)
├── docs/                banner and screenshots
├── patches/             changes applied to upstream sources
├── scripts/             mod downloader and Adapter fix
└── mods.txt             mods used by the tests
```

## ❓ FAQ

**Is this an official Sinytra project?**
No. Please do not report problems with this port to the upstream authors.

**Does the server need the bridge too?**
Yes. Client and server need the same bridge jars.

**Does it work on other Minecraft or NeoForge versions?**
It is built and tested only for Minecraft 26.3 with NeoForge 26.3.0.119.

## 🙏 Credits

- [Sinytra](https://github.com/Sinytra) for Connector, Launchpad and Forgified Fabric API
- [BluSpring](https://github.com/BluSpring) for the 26.3 port of Forgified Fabric API
- [FabricMC](https://github.com/FabricMC) for Fabric API

## 📄 License

The upstream projects keep their own licenses: Connector is [MIT](https://github.com/Sinytra/Connector/blob/HEAD/LICENSE), Launchpad is [GPL-3.0](https://github.com/Sinytra/Launchpad/blob/HEAD/LICENSE), Forgified Fabric API is [Apache-2.0](https://github.com/BluSpring/ForgifiedFabricAPI/blob/HEAD/LICENSE).
