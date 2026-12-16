## Quest Icons 1.3.8 (Minecraft 26.3)

Pack makers can move key bindings to new keys in an update, without touching the keys a player chose.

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

Quest books and worlds from 1.3.0 to 1.3.7 load as they are.
