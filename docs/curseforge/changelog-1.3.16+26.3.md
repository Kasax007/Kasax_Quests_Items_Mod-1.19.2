## Quest Icons 1.3.16 (Minecraft 26.3)

Eight more pack fixes: one for Storage Drawers and seven for the Fabric ports of Mystical Agriculture and its library
Cucumber. Like all pack fixes they are off unless the pack switches them on (`"pack_fixes"` in
`config/questsicons/pack_options.json`), and each one is only used when its mod is installed.

### Pack fix: the Balanced Fill Upgrade of Storage Drawers

- **For pack makers:** new switch `drawer_balance_loop`, only with Storage Drawers. Worth having in every pack with that mod.
  Needed on the server.
- The Balanced Fill Upgrade keeps an item at the same level in all drawers of a controller. In some storage rooms this
  calculation did not come to an end and held up the server. Quest Icons now does it wherever Storage Drawers cannot.
- Every item is spread as evenly as the drawers allow, and nothing is lost. Where Storage Drawers got it right before,
  the level stays the same.
- The same upgrade also lost items in a few rare cases, and no longer does: when a drawer was in reach of two
  controllers, when it shared its item with a drawer that has the Creative Vending Upgrade, when a compacting drawer
  with loose pieces in it was filled to the brim, and when the drawers held more than 2.1 billion pieces of one item
  together.

### Pack fixes: Mystical Agriculture and Cucumber (Fabric ports for 26.3)

- **For pack makers:** seven new switches. All of them are needed on the server; `cucumber_tool_order` and
  `mystical_claims` also belong into the client's settings, so that both sides agree.
- `cucumber_energy_insert`: a machine without room for more energy could answer a power cable with a negative amount, and
  the cable then reported an error in every tick. The machine takes nothing now.
- `cucumber_slot_saved`: items that were shift-clicked onto a stack that was already in a machine were not always saved
  with the world. They are now.
- `cucumber_tool_order`: Cucumber let every tool in the game do its work before the mined block was gone. The Tech
  Reborn drills and jackhammers with their area mode therefore lost the drop of the block in the middle. Tools of other
  mods work in the game's own order again, those of Mystical Agriculture as their mod wants it.
- `mystical_altars`: the Infusion Altar and the Awakening Altar only go by what lies on their pedestals at that moment.
  This also ends a crash of the Infusion Altar.
- `mystical_duplicates`: Tinkering Tables and Harvesters give back exactly what is in them.
- `mystical_claims`: with Open Parties and Claims, a Harvester and the Tilling and Pathing augments stay out of other
  players' claims. On your own land and on free land nothing changes.
- `mystical_enchanter`: the Enchanter refused enchantments that go together (Sharpness and Unbreaking) and allowed those
  that do not (Sharpness and Smite). It is the right way round now.

Quest books and worlds from 1.3.0 to 1.3.15 load as they are.
