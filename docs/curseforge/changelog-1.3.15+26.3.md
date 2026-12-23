## Quest Icons 1.3.15 (Minecraft 26.3)

Four more pack fixes and a small one for the server list. Like all pack fixes the four are off unless the pack switches them on
(`"pack_fixes"` in `config/questsicons/pack_options.json`).

### Pack fix: thrown out after a respawn near a jukebox

- **For pack makers:** new switch `chunk_refresh_kick`.
- With Cooking for Blockheads, a player whose home has a jukebox next to a chest (or any other block that stores
  something, up to three blocks away) could be thrown out with "Network Protocol Error" right after dying and
  respawning nearby. The jukebox looks for a cow jar beside it at the very moment the chunk is being replaced.
- The chunk is now cleared in a way that does not mind such a look. Needed in the client.

### Pack fix: running Tech Reborn machines cost the server less

- **For pack makers:** new switch `techreborn_recipe_lookup`, only with Tech Reborn.
- Every running machine went through all recipes of the game in every tick to find its own kind. In a large modpack with
  13,000 recipes that was 1.7 to 2.8 ms of server time per machine. The machine now gets its own recipes directly, the
  same ones in the same order. Needed on the server.

### Pack fix: a quarry behind a Tesseract stopped the server

- **For pack makers:** new switch `quarryplus_energy_overflow`, only with QuarryPlus.
- Tech Reborn cables that power a QuarryPlus machine through a Tesseract ask how much it would take, with the largest
  number there is. The quarry calculated past the end of its numbers and answered "-1". The Tesseract reported an error
  for every cable in every tick, and with Neruina installed the server stopped itself after ten of them, again and again.
- The quarry now only looks at the part that fits. Needed on the server.

### Pack fix: flying in an RFTools field stopped every few seconds

- **For pack makers:** new switch `flight_cut_off`, only with PlayerAbilityLib (a part of Essential Commands).
- On servers with Essential Commands, everybody who flew in the field of an RFTools Environmental Controller dropped out
  of the air about every nine seconds. A check in PlayerAbilityLib ended the flight each time the field renewed itself.
- The flight now goes on as long as flying is allowed. Needed on the server.

### Default servers: one server, several addresses

- **For pack makers:** an entry in `default_servers` (`config/questsicons/pack_options.json`) can now name the server's
  other addresses: `"other_addresses": ["play.example.com"]`.
- A player who already had the server in the list under one of those (a host name instead of the number, for example)
  got it a second time. The mod now sees that it is the same server and leaves the list as it is.

Quest books and worlds from 1.3.0 to 1.3.14 load as they are.
