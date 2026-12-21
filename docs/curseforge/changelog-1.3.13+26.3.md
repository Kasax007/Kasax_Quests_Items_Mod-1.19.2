## Quest Icons 1.3.13 (Minecraft 26.3)

Choose how you join a quest team, and two pack fixes for servers.

### Quest teams: choose how you join

- When you join a team and bring progress the team does not have yet, `/quests team join <player>` now asks you how:
  - **Combine**: keep both. Every quest done by you or by the team counts as done (what 1.3.12 always did).
  - **Take the team's**: you take over the team's progress. Quests only you had done count as not done.
  - **Keep mine**: the team takes over your progress instead of its own.
  - **Start over**: you and the team start the quests from the beginning.
- Click a choice in the chat, or type it: `/quests team join <player> combine|team|mine|fresh`.
- **Keep mine** and **Start over** replace the progress of everyone in the team, so the team owner has to agree. The
  owner gets a request with Accept and Decline (`/quests team accept|decline <player>`); it runs out after 5 minutes.
- Rewards you already claimed stay claimed, whatever you choose, so nothing can be claimed twice.
- If you bring nothing new (a new player, for example), you join right away as before.

### Pack fixes for servers

- **For pack makers:** two new switches in `"pack_fixes"` (`config/questsicons/pack_options.json`). Like all pack
  fixes they are off unless the pack switches them on.
- `ledger_container_close` (only with Ledger): closing a container could crash the whole server. Ledger notes what a
  player puts into a container and logs it when the screen closes. If an item changed after Ledger noted it, Ledger's
  own lookup failed, and when the player then left the game, that error ended the server tick (twice on our community
  server). Now Ledger's note is rebuilt before Ledger reads it, so the change is still logged. Should Ledger's logging
  fail anyway, the container just closes and the server keeps running.
- `worldgen_read_warnings`: Minecraft 26 logs an error for every block a structure reads outside the chunks it may
  change. Some structures do that thousands of times each (the overrun villages of The Graveyard: our server's log grew
  by 1.4 million lines a day). Now the first three lines of each structure are logged and the rest are counted, with a
  count line at 1,000, 10,000 and so on. World generation is unchanged.

### Also new since 1.3.11

- Joining a team adds your progress to the team, leaving a team keeps a copy of what you did together, and the owner
  can rename the team (1.3.12). Pack fix `ledger_fake_players`: a machine's fake player no longer stops Ledger from
  saving (1.3.11).

Quest books and worlds from 1.3.0 to 1.3.12 load as they are.
