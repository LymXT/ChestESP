# Changelog

## v4.0 (MC `26.3`) / v1.0 (MC `26.4`, `26.4.1`)

### Added
- **Multi-version build with Stonecutter (`0.10.1`)** supporting Minecraft `26.3`, `26.4`, and `26.4.1` from a single codebase.
- **New storage categories:**
  - Barrels (`BarrelBlockEntity`, `#B86B2D`)
  - Hoppers (`HopperBlockEntity`, `#9AA0A6`)
  - Furnaces (`AbstractFurnaceBlockEntity` — furnace, blast furnace, smoker, `#D94F1E`)
- **JSON configuration (`config/chestesp.json`)** with built-in `Gson` — configurable scan radius (`8`–`128` blocks, default `64`) and per-category toggles.
- **Lightweight vanilla settings screen** (`ChestESPScreen`) with radius slider, 8 category toggles, Reset, and Done buttons (no Cloth Config required).
- **Optional Mod Menu integration** (`compileOnly`, not required at runtime).
- **Custom `Chest ESP` keybind category** (`key.category.chestesp.main`) in Controls → Key Binds.
- **Automated GitHub Actions CI & Release workflow** building all three JARs on JDK 25 (`fabric-loom:1.20.2`, Gradle `9.9.4`).

### Changed
- ESP is now **disabled by default** on world join until toggled on with `V`.
- Default keybind to open settings changed from `O` to **`I`**.
- Toggle chat feedback now uses localized translation keys (`en_us`, `uk_ua`, `ru_ru`) instead of a hardcoded string.
- `fabric.mod.json` now uses `processResources` placeholders for `version`, `minecraft_version`, and `loader_version`; Java requirement updated to `>=25`.
- Wrapped `Screen.extractRenderState` signature difference between `26.3` and `26.4+` with a Stonecutter directive.

### Artifacts
- `ChestESP-4.0+mc26.3.jar` (Fabric Loader `>=0.19.5`, Fabric API `0.163.0+26.3`)
- `ChestESP-1.0+mc26.4.jar` (Fabric Loader `>=0.20.1`, Fabric API `0.169.4+26.4`)
- `ChestESP-1.0+mc26.4.1.jar` (Fabric Loader `>=0.20.1`, Fabric API `0.170.1+26.4.1`)

---

## v3.1 (MC `26.3`)
- Added Ukrainian localization (`uk_ua`).
- Through-wall highlighting for regular chests, trapped chests, ender chests, shulker boxes, and chest minecarts using the native Gizmos API.
