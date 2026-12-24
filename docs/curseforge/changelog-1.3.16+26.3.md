## Quest Icons 1.3.16 (Minecraft 26.3)

One more pack fix. Like all pack fixes it is off unless the pack switches it on (`"pack_fixes"` in
`config/questsicons/pack_options.json`).

### Pack fix: the Balanced Fill Upgrade of Storage Drawers

- **For pack makers:** new switch `drawer_balance_loop`, only with Storage Drawers. Worth having in every pack with that mod.
  Needed on the server.
- The Balanced Fill Upgrade keeps an item at the same level in all drawers of a controller. In some storage rooms this
  calculation did not come to an end and held up the server. Quest Icons now does it wherever Storage Drawers cannot.
- Every item is spread as evenly as the drawers allow, and nothing is lost. Where Storage Drawers got it right before,
  the level stays the same.
- The same upgrade also lost items in a few rare cases, and no longer does: when a drawer was in reach of two
  controllers, when it shared its item with a drawer that has the Creative Vending Upgrade, when a compacting drawer
  with loose pieces in it was filled to the brim, and when the drawers held more than 2.1 billion pieces of one item
  together.

Quest books and worlds from 1.3.0 to 1.3.15 load as they are.
