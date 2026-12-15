## Quest Icons 1.3.7 (Minecraft 26.3)

The quest book can change its colours.

- **Theme button** in the top bar of the quest book: Purple (the original look), Blue, Cyan, Green, Red, Orange, Pink, Gray, or **Custom...** with a colour of your own (for example `2E7D32` for a dark green). The new colours show at once, in the quest book and in the editor screens. Your choice is saved for you in `config/questsicons/client.json`.
- Green for done, gold for rewards and red for errors keep their colours in every theme, so they still mean the same.
- **For pack makers:** the book settings (edit mode, **Book** in the top bar) have a **Theme** too. Every player who keeps "Book default" in the Theme menu gets it. In the quest files it is one line in `data.snbt`, for example `theme: "green"`, or `theme: "custom"` with `theme_color: "#2E7D32"`.
- Fix: a task with two allowed items now reads "X or 1 other item" instead of "1 other items".

Quest books and worlds from 1.3.0 to 1.3.6 load as they are.
