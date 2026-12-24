## Quest Icons 1.3.17 (Minecraft 26.3)

### Pack fix: Nameless Trinkets on a server

- **For pack makers:** new switch `nameless_trinkets_server` in `"pack_fixes"` (`config/questsicons/pack_options.json`), only
  with Nameless Trinkets. Worth having in every pack with that mod. Needed on the server only; players do not have to update.
- One class of Nameless Trinkets 1.3.2 could not be loaded by a dedicated server, and the server stopped. With the fix the
  server loads it, and the trinket does there what it does in single player.
