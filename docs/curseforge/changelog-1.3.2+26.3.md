## Quest Icons 1.3.2 (Minecraft 26.3)

A small update for pack makers.

- **New pack option for Upgraded Iron Chests:** that mod tidies every chest a player opens - it moves the stacks together to the first slots, vanilla chests too - and it turns this on for every player in every world. A pack can now switch it off by default: put `{ "upgraded_iron_chests_tidy": "off_by_default" }` into `config/questsicons/pack_options.json`.
- The file is read on the server each time it starts, so it belongs into the server pack. In singleplayer the player's own game is the server, so it belongs into the client pack too.
- Quest Icons then switches the chest mod's setting "Keep stored items tidy" off once for every player in each world and on each server, when the player joins. After that the player's own choice counts: whoever likes tidy chests turns it on again with the gear button below the inventory (not in Creative mode), and it stays on. Players who have already played there get one line in the chat that says so.
- Without that file Quest Icons changes nothing.

Quest books and worlds from 1.3.0 and 1.3.1 load as they are.
