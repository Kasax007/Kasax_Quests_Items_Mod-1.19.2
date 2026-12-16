## Quest Icons 1.3.8 (Minecraft 26.3)

Pack makers can move key bindings to new keys in an update, without touching the keys a player chose, and put their own
server into the multiplayer list, without touching the player's servers.

- **For pack makers:** new option `key_migrations` in `config/questsicons/pack_options.json`. Each migration has an id and the keys to move, with the names from `options.txt`:

  ```json
  "key_migrations": [
    {
      "id": "spell-keys",
      "keys": {
        "key.loadToolbarActivator": {"from": "key.keyboard.x", "to": "key.keyboard.period"},
        "keybindings.spell_engine.spell_hotbar_1": {"from": "key.keyboard.unknown", "to": "key.keyboard.x"}
      }
    }
  ]
  ```

- A migration runs once in every game folder, at the next start. A key binding moves only if it is still on `from` (the pack's old key), and only if `to` is free then. Keys the player changed stay as they are.
- No new double bindings: if another key binding is already on `to`, that move is skipped and the log says why. Bindings the same migration moves away and the F3 combinations do not count.
- The ids that ran are kept in `config/questsicons/applied_key_migrations.txt` (a player file, do not ship it). A key the player sets later is never moved back. For more changes in a later version, add a migration with a new id.

- **Default servers (for pack makers):** new option `default_servers` in the same file. The server is added once, at the top of the multiplayer list (or `"position": "bottom"`):

  ```json
  "default_servers": [
    {"id": "community-server", "name": "My Pack Community Server", "address": "play.example.com"}
  ]
  ```

- The player's servers stay as they are, in their order. If the list already has the address (with or without the port 25565), nothing is added. A server the player joined with Direct Connect is shown in the list with your name, like the game does when a player adds it.
- Each id runs once per game folder and is kept in `config/questsicons/applied_default_servers.txt` (a player file, do not ship it). A player who deletes the server does not get it back. Never ship `servers.dat` itself: it would replace the player's list.

Quest books and worlds from 1.3.0 to 1.3.7 load as they are.
