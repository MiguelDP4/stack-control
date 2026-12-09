# Stack Control

**Stack Control** is a lightweight, zero-extra-dependency Fabric mod for **Minecraft 26.4** that gives you complete control over item stack sizes — from `1` up to **`1,000,000`** — via a clean JSON config file or directly in-game through **Mod Menu**.

## Features

- **Configurable up to 1,000,000 per stack:** Lifts Minecraft's hardcoded `99` cap across item components, world save/load codecs, inventories, chests, hoppers, furnaces, and dropped item entities.
- **Native In-Game Config Screen (Mod Menu):** Built with native Minecraft widgets — no Cloth Config or YACL required. Edit general options, categories, item overrides, and tag overrides directly in-game.
- **Flexible Rule Priority (highest to lowest):**
  1. **Safety Guards (optional, enabled by default):** Keeps damageable items (tools, weapons, armor) and container items (Shulker Boxes, Bundles) at `1`.
  2. **Exact Item Overrides (`itemOverrides`):** e.g. `"minecraft:ender_pearl": 64`, `"minecraft:cobblestone": 10000`.
  3. **Tag Overrides (`tagOverrides`):** Works with vanilla and modded tags, e.g. `"#minecraft:planks": 256`, `"#c:ingots": 512`.
  4. **Built-in Categories (`categoryOverrides`):** `potions`, `stewsAndSoups`, `buckets`, `beds`, `boatsAndRafts`, `minecarts`, `saddles`, `enchantedBooks`, `musicDiscs`, `banners`, `signs`.
  5. **Vanilla Base Size Rules (`rulesByVanillaStackSize`):** Remap all vanilla `64`, `16`, or `1` stack items globally.
- **Clean Slot Rendering for Large Stacks:**
  - Compact formatting (`1.2K`, `10K`, `901K`, `1M`) with automatic text scaling so 3- and 4-character counts always fit neatly inside the 16×16 slot.
  - Exact count displayed in the item tooltip (`Stack: 12,450 / 1,000,000`).
- **Multiplayer & LAN Sync:** Automatically syncs the server/host stack configuration to joining clients (works with dedicated servers, LAN, and Essential) and restores your local config on disconnect.
- **Bilingual UI:** Automatically switches between **English** (`en_us`) and **Spanish** (`es_es`, `es_mx`) based on your Minecraft language.

## Commands

- `/stackcontrol reload` — Reloads `config/stack-control.json` live and broadcasts updated rules to all connected players.
- `/stackcontrol inspect` — Shows the held item's registry ID, vanilla stack size, and active configured stack size.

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
- **Required:** Fabric API
- **Optional:** Mod Menu (for the in-game configuration screen)

## License

MIT License — Created by Miguel Dubois.
