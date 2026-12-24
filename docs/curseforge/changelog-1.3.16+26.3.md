## Quest Icons 1.3.16 (Minecraft 26.3)

Sixteen more pack fixes: one for Storage Drawers and fifteen for the Fabric ports of Mystical Agriculture and its library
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

- **For pack makers:** fifteen new switches. `mystical_overlay` is needed on the client, all others on the server;
  `cucumber_tool_order`, `cucumber_big_slots`, `cucumber_take_out`, `mystical_claims` and `mystical_augments` also belong
  into the client's settings, so that both sides agree.
- `cucumber_energy_insert`: a machine without room for more energy could answer a power cable with a negative amount, and
  the cable then reported an error in every tick. The machine takes nothing now.
- `cucumber_slot_saved`: items that were shift-clicked onto a stack that was already in a machine were not always saved
  with the world. They are now.
- `cucumber_tool_order`: Cucumber let every tool in the game do its work before the mined block was gone. The Tech
  Reborn drills and jackhammers with their area mode therefore lost the drop of the block in the middle. Tools of other
  mods work in the game's own order again, those of Mystical Agriculture as their mod wants it.
- `cucumber_sync_rate`: a running machine sent all of its data to every player around it in every tick, 20 times a second.
  Now it does so twice a second, which saves a server with many farms a lot of traffic. A change after a pause still shows
  at once.
- `cucumber_big_slots`: some slots hold up to 512 items (Enchanter, Soulium Spawner). One click takes one stack out of
  them now, because Minecraft cannot save a bigger one in an inventory. A comparator shows how full such a machine really
  is, from 0 to 15, and pipes see the real size of the slot.
- `cucumber_take_out`: a normal click and the drop key now take items out of the input and fuel slots of a machine. Only
  shift-click and the number keys did before.
- `cucumber_unknown_items`: when a mod was removed from a pack, a machine that held one of its items lost everything else
  as well. Now only that item is gone.
- `mystical_altars`: the Infusion Altar and the Awakening Altar only go by what lies on their pedestals at that moment.
  This also ends a crash of the Infusion Altar.
- `mystical_duplicates`: Enchanters, Tinkering Tables and Harvesters give back exactly what is in them, and Experience
  Capsules count the same points as the mod Clumps.
- `mystical_claims`: with Open Parties and Claims, a Harvester and the Tilling and Pathing augments stay out of other
  players' claims. On your own land nothing changes. A Harvester works for whoever claimed the land it stands on, so put it
  on your own claim: from free land it only reaches into claims that are open to everybody.
- `mystical_enchanter`: the Enchanter refused enchantments that go together (Sharpness and Unbreaking) and allowed those
  that do not (Sharpness and Smite). It is the right way round now. An enchantment always costs what its recipe says.
- `mystical_augments`: what an armour augment gives (hearts, step height, flight) always ends when the armour comes off, and
  armour in the off hand does not count as worn. A Flight augment that comes off leaves the Ethereal Wings of Nameless
  Trinkets their flight.
- `mystical_soul_jars`: with 32 or more Soul Jars in the inventory no souls were collected. They are now.
- `mystical_fuel`: a machine that burns a bucket of lava keeps the empty bucket, as a furnace does.
- `mystical_overlay`: who looks at an Awakening Altar can read how much essence is still missing, for example 7/10. The
  numbers were wrong, and drawn without any opacity. The ghost pedestals, which show where the real ones belong, are there
  with shaders as well (at half the size).

Quest books and worlds from 1.3.0 to 1.3.15 load as they are.
