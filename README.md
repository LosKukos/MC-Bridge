<div align="center">

# 🌉 MC-Bridge

**Fabric módy na NeoForge pro Minecraft 26.3**

![Minecraft](https://img.shields.io/badge/Minecraft-26.3-62B47A?style=for-the-badge)
![NeoForge](https://img.shields.io/badge/NeoForge-26.3.0.119-F16436?style=for-the-badge)
![Stav](https://img.shields.io/badge/stav-experimentální-yellow?style=for-the-badge)

[![Build](https://github.com/LosKukos/MC-Bridge/actions/workflows/build.yml/badge.svg)](https://github.com/LosKukos/MC-Bridge/actions/workflows/build.yml)
[![Test klienta](https://github.com/LosKukos/MC-Bridge/actions/workflows/client.yml/badge.svg)](https://github.com/LosKukos/MC-Bridge/actions/workflows/client.yml)

[Instalace](#-instalace) · [Otestované módy](#-otestované-módy) · [Řešení problémů](#-řešení-problémů) · [Jak to funguje](#-jak-to-funguje)

</div>

---

Neoficiální port [Sinytra Connectoru](https://github.com/Sinytra/Connector) na Minecraft 26.3. Funguje na klientovi i na dedicated serveru a není šitý na konkrétní módy.

## 📦 Instalace

Stejný postup platí pro **klienta i server**.

1. Nainstaluj **NeoForge 26.3.0.119**.
2. Stáhni všechny tři soubory ze složky [`bridge/`](bridge) a dej je do `mods/`:

   | Soubor | K čemu je |
   |---|---|
   | `connector-…-full.jar` | překládá Fabric módy pro NeoForge |
   | `launchpad-…-full.jar` | načítá Fabric módy |
   | `forgified-fabric-api-….jar` | náhrada za Fabric API |

3. Do `mods/` přidej svoje módy, včetně jejich závislostí.

> [!IMPORTANT]
> **Fabric API neinstaluj**, už je součástí bridge.

> [!TIP]
> Když má mód i nativní NeoForge verzi, použij tu.

### Aktualizace bridge

Nahraď všechny tři jary a smaž složku `.cache/connector` v adresáři instance (na serveru v jeho kořeni). Jinak můžou zůstat staré přeložené módy.

## ✅ Otestované módy

| Mód | Verze | Loader |
|---|---|---|
| Farmer's Delight Refabricated | 3.6.31 | Fabric |
| Hands-On Delight | 1.9.0 | Fabric |
| Hands-On Vanilla | 1.4.0 | NeoForge |
| Diegesis (závislost) | 1.0.0-beta.26 | NeoForge |

**Ověřeno automaticky:** start dedicated serveru, připojení klienta, položení bloků Farmer's Delight a krájení na prkénku.

**Neověřeno:** vaření v hrnci a na pánvi, dlouhodobé hraní.

## ⚠️ Omezení

- **Ne každý Fabric mód poběží.** Módy, které hodně zasahují do vnitřností hry, můžou kolidovat s úpravami NeoForge. Příklad: Fabric verze Lithium padá.
- Fabric API odpovídá verzi **0.162.0**. Kontrola minimální verze je vypnutá, takže mód vyžadující novější API se načte, ale může spadnout.

## 🔧 Řešení problémů

| Problém | Co s tím |
|---|---|
| `Found 1 incompatible Fabric mod` | Některé části módu nejdou napojit. Kontrolu lze vypnout v `config/connector.json` (`enableMixinSafeguard`), ale dotčené funkce nemusí fungovat. |
| Pád po aktualizaci jarů | Smaž `.cache/connector`. |
| Jiný pád | Pošli `logs/latest.log` nebo crash report. Podrobnosti o překladu jsou v `.cache/connector/patch_audit.txt`. |

## ⚙️ Jak to funguje

Jary se sestavují v GitHub Actions z upstreamu, na který se aplikují úpravy z tohoto repa:

| Projekt | Zdroj | Úpravy |
|---|---|---|
| Connector | [Sinytra/Connector](https://github.com/Sinytra/Connector) `26.2.x` | [`connector.patch`](patches/connector.patch), [`PatchAdapter.java`](scripts/PatchAdapter.java) |
| Launchpad | [Sinytra/Launchpad](https://github.com/Sinytra/Launchpad) `26.2.x` | [`launchpad.patch`](patches/launchpad.patch) |
| Forgified Fabric API | [BluSpring/ForgifiedFabricAPI](https://github.com/BluSpring/ForgifiedFabricAPI) `26.3` | [`ffapi.patch`](patches/ffapi.patch) |

| Workflow | Co dělá |
|---|---|
| [`build.yml`](.github/workflows/build.yml) | sestaví jary, otestuje server a uloží je do `bridge/` |
| [`client.yml`](.github/workflows/client.yml) | spustí klienta, připojí ho na server a vyzkouší bloky |

**Test vlastních módů:** přidej jejich Modrinth slugy do [`mods.txt`](mods.txt) a pushni. Build s nimi nastartuje server a potom proběhne test klienta.

## 📄 Licence

Upstream projekty mají vlastní licence: Connector [MIT](https://github.com/Sinytra/Connector/blob/HEAD/LICENSE), Launchpad [GPL-3.0](https://github.com/Sinytra/Launchpad/blob/HEAD/LICENSE), Forgified Fabric API [Apache-2.0](https://github.com/BluSpring/ForgifiedFabricAPI/blob/HEAD/LICENSE). Tento port není s jejich autory nijak spojený, chyby z něj nehlas jim.
