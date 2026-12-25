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
- **Color coded.** A stripe down the left of each card and its bar show the kind of task: daily tasks gray, custom
  goals tan, quests blue, achievement diaries green, Tears of Guthix tasks light gray with a green box around the stone
  bowl (all can be changed in the settings). Cards are shaded red when behind and green when ahead; overdue goals get a
  red OVERDUE tag; favorites have a gold star and title; done cards are half gray.
- **In-game overlay:** a small box per goal with its icon and today's bar, shaded like its card. Choose what it shows
  (Dailies, Favorites, Dailies & Favorites, or Goals with due dates), or pick per goal with right-click > Show on
  overlay. Done goals leave the overlay unless you tick Keep on overlay once done. Three sizes; hover a box for
  its numbers and due date.
- **Pop-ups:** a small ring card slides out from the left edge when a goal is done for today or complete (three sizes,
  2 to 10 seconds).
- **Progress bars:** when a goal goes up (XP, KC, points), its bar for today shows under the XP drops for a few
  seconds; several stack, and the goal closest to done for today shows first.
- **One Home page you arrange yourself** by dragging cards; it keeps its order day to day. A **filter**
  (type, group, favorites, long-term) and a **search** box. **Dailies** and **Goals** tabs show just the every-day
  tasks or just the one-time goals, in the same order. A **Notes** tab holds your own notes for each account.
- **Future goals:** no due date needed. Set one later and what's left becomes the daily plan.
- **Overdue help:** right-click for Due tomorrow, a suggested extension from your last 7 days, Rebuild, or Mark as missed
  (the first three work on goals that aren't overdue too).
  Restoring a missed goal tries again with the same amount and number of days.
- **Groups and requirements:** put goals in your own groups (a goal can be in several), make a goal wait for others
  (it's locked until they're done), or add a completion goal that finishes itself when its requirements are done.
- **Archive** with Finished and Missed sections, keeping each goal's history.
- **Mark complete** on any goal, with Undo.
- **Chat reminders** the day before a goal is due and when it becomes overdue (each can be turned off).
- **Farming and bird house runs:** a daily goal for herb, allotment, tree, fruit tree, hardwood, special tree or
  bird house runs. Plant at least the set number of different patches (5 herb patches, 4 bird houses...) and the
  run counts (extra patches join it); replanting a patch already in the run starts a new one. Choose how many runs a day and whether Farming Guild patches
  count. The card shows when the next run is ready; a ready run moves to the top of Home, gets a blue outline on the
  overlay, and can show a pop-up and a chat message.
- **Check farming contract:** checks a day on your Farming Guild contract plant (planting it, harvesting it, clearing a dead
  plant, checking or inspecting it). On days the plant can't be ready again, the goal waits instead of being missed.
- **Tears of Guthix helper:** pick the skill you want it to train, see what to catch up first, and when you can go next
  (counted to the game reset, with hours in the last day; it also reads the Tears of Guthix quest journal). Catch-up tasks keep up: if the skill you picked gains XP, their targets rise to still pass it.
- **Quest, miniquest and achievement diary goals** that complete by themselves and show how many requirements
  are done. Missing skill levels, quests, quest points and combat levels can be added as goals automatically,
  each sub-quest in its own group, in the quest's or diary's color. Also **quest point** and **combat level** goals.
- **Skills tab, Quest list and Achievement Diaries right-click:** "Add a goal to Steady Goals" (for diaries, one per
  tier you haven't claimed).
- **Search understands OSRS short names** such as `rc`, `cox`, `mm2` and `ds2`.
- **Due date or number of days**, a calendar picker, and "Start tomorrow".
- Boss KC also fills in from what RuneLite already remembers (kill messages, the Boss Kill Log, `!kc`) and from the
  collection log page when you open it. The boss list has over 70 bosses, raids and chests (such as Lunar Chests).
  A KC goal is the number of kills to get by the due date, like an XP gain. Points goals work the same way
  (points to gain from what you have now).
- **Mark complete for today** (right-click a daily task) for anything the plugin can't see.
- **Expand** a goal for its overall progress, days left and a chart of your daily progress. Combat level goals show
  which single skill raises get you there. A multi-day goal that's done for today still shows how far along the whole
  goal is, split into its planned days with a mark for today.
- **Icons** from the game on every card: the skill or boss by default, or pick any skill, boss, game icon or item (untradeable items too).
- **OSRS-style numbers:** 100k, 1.23M. KC is always whole kills.
- Goals are saved separately for each account, with automatic daily backups. **...** lets you export goals to a file,
  import them again, or restore a backup. Saved goals that can't be read are never overwritten.

Quest and diary requirements come from the [Quest Helper](https://github.com/Zoinkwiz/quest-helper) plugin's data
(BSD 2-Clause, Copyright (c) 2020, Zoinkwiz), copied into this plugin; nothing is looked up online.

Farming patch data (patches, crops and growth times) is copied from RuneLite's own Time Tracking plugin
(BSD 2-Clause, copyright notices kept in each file).

This plugin only reads game information. It never clicks, types or acts in the game for you.

## Using it

1. Open the panel from the sidebar (calendar icon).
2. Click **+ Add goal**, pick what it tracks, set a target and a due date (or choose "Every day").
3. Click a card to expand it, the star to favorite it, and drag it to reorder.
4. Right-click a card to edit it, mark it complete, set your current KC or delete it.
