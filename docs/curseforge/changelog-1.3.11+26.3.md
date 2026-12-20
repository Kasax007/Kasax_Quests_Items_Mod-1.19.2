## Quest Icons 1.3.11 (Minecraft 26.3)

A new pack fix for modpacks: machines no longer stop the logging mod Ledger.

- **For pack makers:** new switch `ledger_fake_players` in `"pack_fixes"` (`config/questsicons/pack_options.json`):

  ```json
  "pack_fixes": {
    "ledger_fake_players": true
  }
  ```

- Ledger 1.3.25 (the newest for 26.3) adds a player to its database, with the name, when the player joins. When a
  player it has never seen does something, it adds the player without a name, the database refuses that, and Ledger
  tries the same batch again and again. From then on it saves nothing at all, and `/ledger inspect` finds nothing new.
  The fake players that machines of other mods use to break or place blocks never join, so one such action is enough.
- With the switch on, Quest Icons adds such a player to Ledger's database with its name first (the name of the
  machine's fake player, cut to 16 characters). Its actions are saved under that name, and everything else is saved
  again. Players Ledger already knows are not touched.
- Like all pack fixes it is off unless the pack switches it on, and it only does something when Ledger is installed.
  It works on the server.

Quest books and worlds from 1.3.0 to 1.3.10 load as they are.
