## Quest Icons 1.3.18 (Minecraft 26.3)

### Pack fix: diagonal glass panes connect

- **For pack makers:** new switch `diagonal_panes` in `"pack_fixes"` (`config/questsicons/pack_options.json`), only with Diagonal
  Windows. Worth having in every pack that has Diagonal Windows and a mod with connected glass, such as Connected Glass with Fusion.
  Needed on the client only; a server does not have to update.
- Clear, borderless and scratched connected glass panes, plain or coloured, showed a frame around every single block as soon as a wall
  ran diagonally, and the straight panes next to it lost their connection too. Now a diagonal wall looks like a straight one: one sheet
  of glass with a border around the outside, also across the corner from straight to diagonal.
- Coloured panes are equally clear everywhere now: no light or dark stripes any more where a diagonal wall begins, ends or meets
  another one.
- Plain glass panes and iron bars keep their look. Both diagonal directions are equally bright now, in every kind of pane.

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
