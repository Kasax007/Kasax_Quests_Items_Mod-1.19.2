## Quest Icons 1.3.10 (Minecraft 26.3)

A new pack fix for modpacks: one broken language file no longer breaks a whole language.

- **For pack makers:** new switch `lang_skip_broken_files` in `"pack_fixes"` (`config/questsicons/pack_options.json`):

  ```json
  "pack_fixes": {
    "lang_skip_broken_files": true
  }
  ```

- Minecraft 26.3 stops loading a language when one mod ships a broken file for it (for example a missing comma). The
  game then shows raw keys such as `gui.done` instead of text, also for vanilla. In a big pack one mod is enough: Chalk
  3.2.0 breaks Korean, Debugify 26.3.0.0 breaks Vietnamese.
- With the switch on, Quest Icons skips such a file and names it in the log. Every other translation loads; only that
  mod's texts stay in English.
- Like all pack fixes it is off unless the pack switches it on. It works on the client (the language is a client
  setting).

Quest books and worlds from 1.3.0 to 1.3.9 load as they are.
