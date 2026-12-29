# ChestESP — Multi-Version Fabric Mod (Minecraft 26.3 / 26.4 / 26.4.1)

[![Minecraft](https://img.shields.io/badge/Minecraft-26.3%20%7C%2026.4%20%7C%2026.4.1-brightgreen.svg)](https://minecraft.net/)
[![Java 25](https://img.shields.io/badge/Java-25+-orange.svg)](https://adoptium.net/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

**ChestESP** is a lightweight, client-side **Fabric** utility mod with **no telemetry**, **MIT license**, and **no required heavy dependencies** (no Cloth Config or bundled libraries). It highlights storage containers and container entities through solid blocks using Minecraft's native Gizmos API, built from a single multi-version **Stonecutter** codebase.

**Developed by:** [LymXT](https://github.com/LymXT)

---

## 📦 Supported Versions

All builds require **Java 25+** and **Fabric API**. Starting with **v5.0**, all supported Minecraft versions share unified mod versioning.

| Minecraft | Mod Version | Artifact | Fabric Loader | Fabric API |
| :--- | :--- | :--- | :--- | :--- |
| `26.3` | `5.0` | `ChestESP-5.0+mc26.3.jar` | `>=0.19.5` | `0.163.0+26.3` |
| `26.4` | `5.0` | `ChestESP-5.0+mc26.4.jar` | `>=0.20.1` | `0.169.4+26.4` |
| `26.4.1` | `5.0` | `ChestESP-5.0+mc26.4.1.jar` | `>=0.20.1` | `0.170.1+26.4.1` |

> **Mod Menu** is completely optional (`compileOnly` integration only — tested with `21.0.3` on `26.3` and `22.0.0-rc.3` on `26.4` / `26.4.1`).

---

## ✨ Highlighted Categories (8)

* 🟧 **Regular Chests** (`ChestBlockEntity`) — Orange (`#FF8800` outline, `0x33FF8800` fill)
* 🟥 **Trapped Chests** (`TrappedChestBlockEntity`) — Crimson Red (`#FF1111` outline, `0x33FF1111` fill)
* 🟦 **Ender Chests** (`EnderChestBlockEntity`) — Electric Cyan (`#00DDFF` outline, `0x3300DDFF` fill)
* 🟪 **Shulker Boxes** (`ShulkerBoxBlockEntity`, all 16 colors) — Neon Purple (`#CC00FF` outline, `0x33CC00FF` fill)
* 🟨 **Chest Minecarts** (`MinecartChest`) — Bright Yellow (`#FFFF00` outline, `0x33FFFF00` fill)
* 🟫 **Barrels** (`BarrelBlockEntity`) — Warm Amber (`#B86B2D` outline, `0x33B86B2D` fill)
* ⬜ **Hoppers** (`HopperBlockEntity`) — Steel Gray (`#9AA0A6` outline, `0x339AA0A6` fill)
* 🟥 **Furnaces** (`AbstractFurnaceBlockEntity` — furnace, blast furnace, smoker) — Brick Red-Orange (`#D94F1E` outline, `0x33D94F1E` fill)

Double chests are automatically merged into a single seamless bounding box.

---

## 📸 Screenshots

![All container categories](docs/screenshots/house-categories.png)
![Chest close-up](docs/screenshots/chest-closeup.png)
![Ocean ruins detection](docs/screenshots/ocean-ruins.png)
![Settings menu](docs/screenshots/settings-menu.png)

---

## 🎮 Controls & Configuration

* **Disabled by default:** ESP starts **off** when entering a world until toggled on.
* **`V`** (Default) — Toggle ChestESP on / off (displays a localized status message in the **Action Bar** above the hotbar; can be disabled via `toggleNotification: false` in `config/chestesp.json`, default `true`).
* **`I`** (Default) or **Mod Menu → ChestESP** — Open the lightweight vanilla settings screen:
  * Scan radius slider: **`8` – `128` blocks** (default: `64`).
  * Master tracer toggle: **`Tracers: ON/OFF`** (default: `OFF`).
  * Toggle buttons for all 8 storage categories + compact per-category tracer toggles (**`T: ON/OFF`**, default: `ON`).
  * **Reset** and **Done** buttons.
* **What's new in v5.0:**
  * Tick-based container scan cache for smooth FPS even at max scan radius (`128` blocks).
  * Container tracers with View Bobbing-aligned origin and near-plane clipping fix for containers behind the camera.
  * Action Bar toggle notification with config-only `toggleNotification` option.
* Both key bindings live under their own **`Chest ESP`** category in `Options → Controls → Key Binds` (`key.category.chestesp.main`).
* Settings are persisted automatically to `config/chestesp.json`.

### Localizations
* `en_us` (English)
* `uk_ua` (Ukrainian)
* `ru_ru` (Russian)

---

## 📁 Repository Structure

```text
ChestESP/
├── .github/workflows/build.yml        # Automated Stonecutter CI & GitHub Release workflow
├── build.gradle                       # Shared Gradle script (Fabric Loom 1.20.2)
├── settings.gradle                    # Stonecutter 0.10.1 setup (26.3, 26.4, 26.4.1)
├── stonecutter.gradle                 # Active Stonecutter version controller
├── versions/
│   ├── 26.3/gradle.properties         # mod_version=5.0, Fabric 0.163.0+26.3
│   ├── 26.4/gradle.properties         # mod_version=5.0, Fabric 0.169.4+26.4
│   └── 26.4.1/gradle.properties       # mod_version=5.0, Fabric 0.170.1+26.4.1
└── src/main/
    ├── java/com/example/mysecondmod/
    │   ├── ChestESPClient.java        # Entrypoint, keybinds, scanning & Gizmo rendering
    │   ├── ChestESPConfig.java        # JSON config manager (config/chestesp.json)
    │   ├── ChestESPModMenuIntegration.java # Optional Mod Menu integration
    │   ├── ChestESPScreen.java        # Vanilla settings screen
    │   ├── ESPCategory.java           # Storage categories & ARGB color palette
    │   └── RenderUtils.java           # Bounding box geometry & Gizmo helper
    └── resources/
        ├── fabric.mod.json            # Mod metadata (templated via processResources)
        └── assets/chestesp/
            ├── icon.png
            └── lang/{en_us,uk_ua,ru_ru}.json
```

---

## 🛠 Building from Source

### Prerequisites
* **JDK 25** or higher (Temurin 25 recommended).

### Build All Versions
```bash
# Linux / macOS
./gradlew build --no-daemon

# Windows (PowerShell)
.\gradlew build --no-daemon
```

Output artifacts:
* `versions/26.3/build/libs/ChestESP-5.0+mc26.3.jar`
* `versions/26.4/build/libs/ChestESP-5.0+mc26.4.jar`
* `versions/26.4.1/build/libs/ChestESP-5.0+mc26.4.1.jar`

Every push to `main` / `mc/**` builds all three versions in GitHub Actions. Pushing a tag matching `mc*-v*` (for example, `mc26.3-v5.0`, `mc26.4-v5.0`, or `mc26.4.1-v5.0`) builds a separate GitHub Release with a single clean `.jar` (without `*-sources.jar`) and loads release notes from `release-notes/<tag>.md` when present.

---

## 📄 License

This project is licensed under the [MIT License](LICENSE).
Copyright (c) 2026 [LymXT](https://github.com/LymXT).
