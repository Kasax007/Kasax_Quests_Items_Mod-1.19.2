## Quest Icons 1.3.7 (Minecraft 26.3)

The quest book can change its colours.

- **For pack makers:** the book settings (edit mode, **Book** in the top bar) have a **Theme**: Purple (the original look), Blue, Cyan, Green, Red, Orange, Pink, Gray, or Custom with a colour of your own. Every player sees it. It is one line in `data.snbt`, for example `theme: "green"`, or `theme: "custom"` with `theme_color: "#2E7D32"`, so it ships with your pack.
- **Theme button:** players can pick their own colours with the new **Theme** button in the top bar of the quest book. "Book default" keeps the pack's theme. The choice is saved for each player in `config/questsicons/client.json`.
- Pack makers who want the same look for everyone switch **Theme button** off in the book settings (`allow_player_theme: false`). The button disappears and everyone sees the pack's theme.
- Green for done, gold for rewards and red for errors keep their colours in every theme, so they still mean the same.
- Fix: loot crates no longer lose their loot. When you opened your last crate and had none of the loot yet (or the loot was something that does not stack, like a sword), the loot went into the crate's slot and was deleted right away. Now it stays there.
- Fix: a task with two allowed items now reads "X or 1 other item" instead of "1 other items".

Quest books and worlds from 1.3.0 to 1.3.6 load as they are.
