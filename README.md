# Steady Goals

A RuneLite side-panel plugin that turns long goals into a short daily chore list.

Instead of grinding 250 Tithe Farm points in one 3-hour sitting, set the goal for 5 days and the
panel tells you what to do today: 50 points. Fall behind and it shows how much extra you need
(`50 (+10)` in red); get ahead and it shows how much you can ease off (`50 (-15)` in green).

## Features

- **Goals with a due date** for skill XP, skill levels, boss KC, minigame points (Tithe Farm, Slayer,
  Nightmare Zone, Giants' Foundry) or anything you count yourself.
- **Every-day tasks** such as "1 Corrupted Gauntlet a day", plus the game's own dailies
  (Zaff's battlestaves, Bert's sand, Miscellania approval and more).
- **Automatic progress.** XP, KC (from the kill count chat message), minigame points and dailies update on their own.
- **Two reset times.** Game dailies reset at the game's daily reset (00:00 UTC); everything else at your local midnight.
- **Today's bar** shows exactly what's needed today, with a marker for the original plan when you're behind or ahead.
- **Colour coded.** Daily tasks light grey, due-date goals blue, red outline when behind, green when ahead,
  gold for favorites, dark grey once done.
- **Two views:** By group (collapsible Favorites, Daily, Custom, Completed today) or Unlocked (move anything anywhere).
- **Favorites** stay at the top; **arrows** reorder tasks for the day; a **Sort** button picks the daily default order.
- **Finished Archive** keeps completed goals and daily tasks you've stopped, with their history.
- **Due date or number of days**, a calendar picker, and "Start tomorrow".
- Boss KC also fills in from what RuneLite already remembers (kill messages, the Boss Kill Log, `!kc`).
  A KC goal is the number of kills to get by the due date, like an XP gain.
- **Mark complete for today** (right-click a daily task) for anything the plugin can't see.
- **Expand** a goal for its overall progress, days left and a chart of your daily progress.
- **Icons** from the game on every card: the skill or boss by default, or pick any skill, boss or item.
- **OSRS-style numbers:** 100k, 1.23M. KC is always whole kills.
- Goals are saved separately for each account, with automatic daily backups. **...** lets you export goals to a file,
  import them again, or restore a backup. Saved goals that can't be read are never overwritten.

This plugin only reads game information. It never clicks, types or acts in the game for you.

## Using it

1. Open the panel from the sidebar (calendar icon).
2. Click **+ Add goal**, pick what it tracks, set a target and a due date (or choose "Every day").
3. Click a card to expand it, the star to favorite it, and the up/down arrows to reorder.
4. Right-click a card to edit it, set your current KC or delete it.
