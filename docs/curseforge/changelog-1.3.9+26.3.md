## Quest Icons 1.3.9 (Minecraft 26.3)

Pack makers can switch on fixes for other mods, all in one place.

- **For pack makers:** new option `pack_fixes` in `config/questsicons/pack_options.json`. Every fix is off unless the pack switches it on, and it only does something when the mods it fixes are installed:

  ```json
  "pack_fixes": {
    "axolotl_legacy_variant": true,
    "decocraft_sink_loop": true,
    "betterend_tree_fur": true,
    "farming_market_displays": true
  }
  ```

- `axolotl_legacy_variant` (More Axolotl Variants API 2.4.0): axolotls saved before the API came into a world loaded as lucy (pink) and kept that colour. They keep their own colour now.
- `decocraft_sink_loop` (Decocraft 4.0.3): some arrangements of sinks (for example a sink on another sink) could crash the server with a StackOverflowError each time their chunk loaded. Such a sink now simply stands on its block.
- `betterend_tree_fur` (BetterEnd): a Lucernia or Tenanea tree (or a bush) next to an already generated chunk could stop End world generation for good. Moved here from Beach Craft.
- `farming_market_displays` (Farming for Blockheads with Not Enough Recipe Book): the Market opened empty. Moved here from Beach Craft.
- The switches are read when the game or the server starts, so a change needs a restart. The log says which fixes are switched on and which are active.

Quest books and worlds from 1.3.0 to 1.3.8 load as they are.
