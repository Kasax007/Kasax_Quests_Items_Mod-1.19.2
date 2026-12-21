## Quest Icons 1.3.12 (Minecraft 26.3)

Quest teams keep everyone's progress, and a pack fix for the logging mod Ledger.

### Quest teams

- **Joining a team adds your progress to the team.** Up to now `/quests team join` dropped everything you had done
  on your own, and the team only had the owner's progress. Now the quests you finished count for the whole team, each
  task keeps the higher progress, and rewards you already took stay taken (team rewards are not given twice).
- **Leaving a team keeps what you did together.** `/quests team leave` used to start you from an empty book. Now you
  take a copy of the shared progress with you.
- **The owner can rename the team.** `/quests team create <name>` made the owner of a shared team leave it. Now it
  renames the team; for any other member it still starts an own team (with a copy of the shared progress).

### Pack fix for Ledger (was 1.3.11, only on our community server)

- **For pack makers:** new switch `ledger_fake_players` in `"pack_fixes"` (`config/questsicons/pack_options.json`).
- Ledger 1.3.25 adds a player it has never seen without a name, the database refuses that, and Ledger tries the same
  batch again and again: from then on it saves nothing at all. The fake players that machines of other mods use (a
  quarry, for example) never join, so one such action is enough. With the switch on, Quest Icons adds such a player
  with its name first, and Ledger saves everything again. Players Ledger already knows are not touched.
- Like all pack fixes it is off unless the pack switches it on, and it only does something when Ledger is installed.

Quest books and worlds from 1.3.0 to 1.3.11 load as they are.
