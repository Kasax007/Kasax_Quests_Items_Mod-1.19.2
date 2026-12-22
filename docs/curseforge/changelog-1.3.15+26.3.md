## Quest Icons 1.3.15 (Minecraft 26.3)

Three more pack fixes. Like all pack fixes they are off unless the pack switches them on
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

Quest books and worlds from 1.3.0 to 1.3.14 load as they are.
