## Quest Icons 1.3.14 (Minecraft 26.3)

Recipes and building plans inside quest texts, a key of its own for vein mining, and names for items whose mod forgot
them.

### Item grids in quest texts

- A line in a quest's description can now draw items in a grid, for a recipe or a building plan:
  `{grid:BPB/.F./.S. B=minecraft:stone_bricks P=minecraft:stone_pickaxe F=minecraft:flint_and_steel S=minecraft:stick result:mymod:my_tool}`
- The rows come first, separated by `/`, one character per slot; `.` is an empty slot. Then every character gets its
  item, or a tag like `#c:ingots/iron` (its items take turns).
- Optional: `result:<item>` with an arrow, `count:<number>` for the result, `align:left|center|right`.
- Hover over an item to see its name. No resource pack is needed.

### Pack fix: a key for vein mining

- **For pack makers:** new switch `vein_miner_key` in `"pack_fixes"` (`config/questsicons/pack_options.json`), only with
  Profet's Veinminer. Like all pack fixes it is off unless the pack switches it on.
- It adds the key **Vein Miner** to Options > Controls > Key Binds (default: the key left of the 1). Hold it while you
  mine an ore and the whole vein comes out. Players can bind any other key.
- Sneaking still works as before, and `/veinminer` still switches vein mining off and on for each player.
- Needed on the server and in the client. Without it in the client, sneaking works as always.

### Pack fix: names a mod forgot

- **For pack makers:** some items show a raw key such as `item.some_mod.some_item` instead of a name, because their mod
  forgot the text. New switch `missing_names` in `"pack_fixes"`, and next to `"pack_fixes"` the names:
  `"missing_names": {"item.some_mod.some_item": "Some Item"}`
- A name is only filled in where there is none, so the mod's own text and every resource pack win.

### Pack fix: RFTools machines respect claims

- **For pack makers:** new switch `rftools_claims` in `"pack_fixes"`, only with RFTools. The RFTools Builder asked claim
  mods before it dug a block, but not before it placed one, so it could build in other players' claims.
- Blocks, liquids, copied and moved blocks, preview blocks and shields now leave out every place where the owner of the
  machine may not build, and the Block and Fluid Absorber stop there. In your own claim your machines work as before.
  Works with every claim mod that listens to Fabric's block break event; tested with Open Parties and Claims. Needed on
  the server only.

### Fix

- Chapter map: a tall chapter no longer opens with its top row of quests under the chapter's title.

Quest books and worlds from 1.3.0 to 1.3.13 load as they are.
