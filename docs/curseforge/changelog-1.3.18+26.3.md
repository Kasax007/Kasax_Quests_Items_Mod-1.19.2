## Quest Icons 1.3.18 (Minecraft 26.3)

### Pack fix: Tech Reborn tanks keep their level

- **For pack makers:** new switch `techreborn_tank_saved` in `"pack_fixes"` (`config/questsicons/pack_options.json`), only with
  Tech Reborn. Worth having in every pack with that mod. Needed on the server only; players do not have to update.
- What a pipe or a Tesseract put into a Tech Reborn tank was not always saved and could be missing after a restart. With the fix it is
  always saved, also in the machines of Tech Reborn that have a tank.

### Pack fix: RFTools lists storages with less work

- **For pack makers:** new switch `mcjtylib_item_views` in `"pack_fixes"` (`config/questsicons/pack_options.json`), only with McJtyLib,
  the library of RFTools. Worth having in every pack with RFTools. Needed on the server only; players do not have to update.
- RFTools goes through an inventory with less work and answers faster.

### A recipe for the endless drawer

- **For pack makers:** new section `"pack_recipes"` in `config/questsicons/pack_options.json`. The first recipe in it is
  `"infinite_drawer_upgrade": true`: with Storage Drawers installed, players can craft the Creative Storage Upgrade, which takes the
  limit off a drawer. A Nether Star in the middle, an Ender Chest on each side of it and a Storage Upgrade (VII) in each corner.
- Off unless the pack switches it on. The file is read again on `/reload`. The recipe shows up in the recipe book and in JEI.
- Needed on the server and in single player; nothing changes for packs without the section.
