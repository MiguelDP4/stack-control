<div align="center">
  <img src="src/main/resources/assets/stack-control/icon.png" alt="Stack Control Icon" width="96" height="96" />

  # Stack Control

  **Configurable item stack sizes (up to 1,000,000) for Minecraft 26.4 Fabric — with a native Mod Menu UI, 1-click presets, auto-scaled slot counts, and multiplayer sync.**

  [![Minecraft 26.4](https://img.shields.io/badge/Minecraft-26.4-62B47A?style=for-the-badge&logo=minecraft&logoColor=white)](https://modrinth.com/mod/stack-control)
  [![Fabric](https://img.shields.io/badge/Loader-Fabric-DBD0B4?style=for-the-badge)](https://fabricmc.net/)
  [![Modrinth](https://img.shields.io/badge/Modrinth-Stack%20Control-00AF5C?style=for-the-badge&logo=modrinth&logoColor=white)](https://modrinth.com/mod/stack-control)
  [![License: MIT](https://img.shields.io/badge/License-MIT-blue?style=for-the-badge)](LICENSE)

  <br />
  <img src="docs/screenshots/hotbar-stacks.png" alt="Stack Control hotbar showing stacks from 64 up to 1M" width="100%" />
</div>

---

## Features

- **Configurable up to `1,000,000` per stack:** Lifts Minecraft's hardcoded `99` cap across item components, world save/load codecs, inventories, chests, hoppers, furnaces, and dropped item entities (`ItemEntity`).
- **Native In-Game Config Screen (Mod Menu):** Built with native Minecraft 26.4 widgets — **zero extra library dependencies** (no Cloth Config or YACL required).
- **1-Click Quick Presets:** Switch instantly between **`Vanilla+`**, **`Builder (256)`**, **`Mega (10K)`**, and **`Max (1M)`** right from the General tab.
- **Flexible Rule Priority (highest to lowest):**
  1. **Safety Guards (enabled by default):** Keeps damageable items (tools, weapons, armor) and container items (Shulker Boxes, Bundles) at `1`.
  2. **Exact Item Overrides (`itemOverrides`):** e.g. `"minecraft:ender_pearl": 64`, `"minecraft:cobblestone": 10000`.
  3. **Tag Overrides (`tagOverrides`):** Works with vanilla and modded tags, e.g. `"#minecraft:planks": 256`, `"#c:ingots": 512`.
  4. **Built-in Categories (`categoryOverrides`):** `potions`, `stewsAndSoups`, `buckets`, `beds`, `boatsAndRafts`, `minecarts`, `saddles`, `enchantedBooks`, `musicDiscs`, `banners`, `signs`.
  5. **Vanilla Base Size Rules (`rulesByVanillaStackSize`):** Remap all vanilla `64`, `16`, or `1` stack items globally.
- **Clean Slot Rendering for Large Stacks:**
  - Compact formatting (`1.2K`, `10K`, `901K`, `1M`) with automatic text scaling so 3- and 4-character counts always fit cleanly inside the 16×16 slot.
  - Exact count shown in the item tooltip (`Stack: 12,450 / 1,000,000`).
- **Multiplayer & LAN Sync:** Automatically syncs the server/host stack configuration to joining clients (works with dedicated servers, LAN, and Essential) and restores your local config on disconnect.
- **Bilingual UI:** Automatically switches between **English** (`en_us`) and **Spanish** (`es_es`, `es_mx`) based on your Minecraft language.

## In-Game Configuration UI

| General & Presets | Categories |
| :---: | :---: |
| ![General Config](docs/screenshots/config-general.png) | ![Categories Config](docs/screenshots/config-categories.png) |

| Exact Item Overrides | Tag Overrides |
| :---: | :---: |
| ![Item Overrides](docs/screenshots/config-items.png) | ![Tag Overrides](docs/screenshots/config-tags.png) |

## Commands

- `/stackcontrol reload` — Reloads `config/stack-control.json` live and broadcasts updated rules to all connected players.
- `/stackcontrol inspect` — Displays the held item's registry ID, vanilla stack size, and active configured stack size.

## Configuration (`config/stack-control.json`)

```json
{
  "enabled": true,
  "maxAllowedStackSize": 1000000,
  "keepDamageableItemsAtOne": true,
  "keepContainerItemsAtOne": true,
  "formatLargeNumbersInGui": true,
  "showExactCountInTooltip": true,
  "rulesByVanillaStackSize": {
    "64": 64,
    "16": 64,
    "1": 1
  },
  "categoryOverrides": {
    "potions": 16,
    "stewsAndSoups": 16,
    "buckets": 16,
    "beds": 16,
    "boatsAndRafts": 16,
    "minecarts": 16,
    "saddles": 16,
    "enchantedBooks": 16,
    "musicDiscs": 16,
    "banners": 64,
    "signs": 64
  },
  "tagOverrides": {
    "#minecraft:beds": 16
  },
  "itemOverrides": {
    "minecraft:ender_pearl": 64,
    "minecraft:totem_of_undying": 1
  }
}
```

## Requirements

- **Minecraft:** `26.4`
- **Mod Loader:** Fabric Loader `>= 0.20.1`
- **Required:** [Fabric API](https://modrinth.com/mod/fabric-api)
- **Optional:** [Mod Menu](https://modrinth.com/mod/modmenu) (for the in-game configuration screen)

> [!WARNING]
> **Uninstalling from an existing world:** Vanilla Minecraft rejects any saved `ItemStack` whose count exceeds vanilla limits (especially stacks above `99`, or items exceeding their vanilla max like `64` ender pearls or `16` potions). If you remove **Stack Control** from a world that currently contains oversized stacks, Minecraft will discard those stacks when loading the world. Always **back up your world** or split oversized stacks down to vanilla limits (`≤ 64` / `≤ 16` / `1`) before uninstalling.

## License

MIT License — Created by Miguel Dubois ([MiguelDP4](https://github.com/MiguelDP4)).
