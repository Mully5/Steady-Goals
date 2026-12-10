# Steady Goals: roadmap

Read-only side-panel plugin. It never clicks, types or automates anything. It only reads game state
(stats, varbits, chat messages, item containers) and shows progress.

## v1 + v1.1 (built; first real test run by Mully 2026-12-09 passed)

Decisions from Mully, 2026-12-08:

- **Own plugin.** v1 is written fresh (package `com.steadygoals`); no code was copied from the Goal Tracker zip, so a new repo works and no fork is needed. If code from that zip (BSD 2-Clause, © 2019 dillydill123) is ported later, add its copyright line to LICENSE and the copied files.
- **Two kinds of task.**
  - *Deadline goals*: reach a target by an end date (250 Tithe Farm points in 5 days, 500k Mining XP in 5 days, 100 KC).
  - *Recurring daily tasks*: no end date, just "do it today" (1 Corrupted Gauntlet kill, Zaff battlestaves, Bert's sand, Kingdom).
- **Two reset clocks.**
  - Tasks tied to the game's daily reset (Zaff, Bert, Kingdom...) reset at 00:00 UTC. That's 6 PM Central in winter
    and 7 PM in summer; the plugin works from UTC so daylight saving takes care of itself.
  - Everything else resets at local midnight.
- **v1 data sources:** minigame points (Tithe Farm, Slayer, Nightmare Zone, Giants' Foundry; varbits/varps), boss KC (chat message "Your X kill count is: N", plus manual entry of current KC),
  skill XP / levels (client stats), game daily tasks (varbits, as RuneLite's Daily Task Indicators plugin does), manual tasks.
- **Progress is automatic** wherever the client exposes the data. Manual entry only seeds a starting value (e.g. current KC).
- **Editable goals:** end date and target (KC, level, XP...) can be changed after creation.
- **Daily target:** original per-day amount = (target - start) / total days. Each day shows
  the original amount plus the adjustment needed to still finish on time:
  - Behind: `100k (+10k)`, red adjustment, task outlined red.
  - Ahead: `100k (-30k)`, gold adjustment, task outlined gold.
  - Worked example, 500k XP over 5 days: day 1 gets 60k, so 440k left / 4 days = 110k: shows `100k (+10k)`.
    Day 1 gets 220k instead, so 280k / 4 = 70k: shows `100k (-30k)`.
- **Colours (latest, 2026-12-08):** daily tasks light grey, due-date goals blue, behind = red outline and red "(+xx)",
  ahead = green outline and **green bold** "(-xx)", favourites = gold outline, done for today / completed = dark grey.
  (Supersedes the earlier "white bold (-xx)" and "gold = ahead".)
- Other point systems (Pest Control, Mahogany Homes, Guardians of the Rift) have no readable value in the client;
  they would need chat-message or interface reading. Not in v1.1.
- **Number format:** OSRS style: 100k, 1.23M. KC is always a whole number, rounded up, written "KC".

Assumptions made in v1 (change if wrong):

- XP goals are entered as "XP to gain"; level goals as a target level (tracked as XP underneath); KC and Tithe goals as a total to reach.
- Point goals track the point balance, so spending points lowers progress.
- "Kingdom" daily = Miscellania approval at 100%.
- Boss KC goals start from the KC RuneLite's Chat Commands plugin remembers, if any (config toggle), else typed in, else the next kill message.
- Goals are saved per account (RuneScape profile).
- Progress gained while playing without RuneLite (e.g. mobile) counts toward the goal on next login, and toward that day's amount.

## v1.1.1: changes from Mully's first test run (built 2026-12-09)

- Due-date goals take **number of days or a due date** (calendar picker); each updates the other. **Start tomorrow?** checkbox:
  nothing is due on the creation day and gains made that day don't count.
- **Views:** By group (collapsible Favourites / Daily / Custom / Completed today; arrows move within a group) and
  Unlocked (one list, arrows move anything except done tasks, which stay in a "Completed today" group at the bottom,
  collapsed by default). Each day starts from the chosen sort.
- **Sort button:** Recommended (favourites, dailies, behind, due soonest), Due soonest, Name, Newest, Oldest.
  Warns that changing it undoes today's arrow moves.
- **Mark as finished** (right-click a daily task): stops it repeating, keeps history. **Finished Archive** tab
  (labelled "Archive") holds those plus completed goals (moved automatically the day after completion). Restore or delete from there.
- Expanded card: top bar reads "x / y due today"; second bar shows progress toward the goal only (e.g. 125k / 250k), not total XP/KC.
- Boss goals: label "KC goal". KC is also taken from RuneLite's Chat Commands memory whenever it changes (kill messages,
  the in-game Boss Kill Log, `!kc` lookups), and "Set current KC" is pre-filled with it.
- Notification settings renamed "Done for today in Chat Box" / "Goal complete in Chat Box".
- Drop-downs are A to Z and searchable (type to filter).

### Shelved from the same test run

- **Changing a daily task's amount** (e.g. 1 KC to 2 KC a day): Mully's suggestion is to keep past days as they were
  (judged against 1 KC) and use 2 KC from the change onward, without breaking the streak. History entries already store each
  day's own target, so this mostly works already; the streak view (v1.4) should judge each day by its stored target.
- **Nicer cards:** softer, rounder, shaded rather than flat single colours. Mully may share examples from other plugins.
- **Small celebration animation** on a card when a task is completed, if the side panel is open.
- **Pop-up notification** for "done for today" and "goal complete": a small drop-down in the game view, clearly smaller
  and different from the collection log / combat achievement pop-ups so it can't be mistaken for them. Plus a settings
  toggle next to the chat box options.

## Shelved features

Answers from Mully, 2026-12-08. Open follow-up questions are marked **Q**.

### Shared: expandable cards and the "today" progress bar (affects v1 too)

- Collapsed card: only today's progress bar. An arrow expands it.
  - Expanded **daily repeatable** task: the streak history strip (see 1).
  - Expanded **custom goal** (due date): overall % bar, "xx d left", and a small bar chart of past daily
    gains with a steady horizontal line at the original daily amount.
- Today's bar, everywhere (side panel and overlay):
  - On track: full bar = today's amount.
  - **Behind:** full bar = original amount + the (+xx) catch-up. A marker shows where the original amount sits.
  - **Ahead:** full bar = original amount. A marker earlier on the bar shows the minimum needed today
    (original amount less the (-xx)).
- Needs per-day history stored for each goal (daily gain, done or not).
- History is capped at 1 year.

### Rename: done 2026-12-09

- Renamed "Daily Goal Tracker" to **Steady Goals** (Mully's pick; "OSRS" and "daily" ruled out). No plugin named
  Steady Goals found on the Plugin Hub. Package `com.steadygoals`, config group `steadygoals`, repo `steady-goals`.

### Goals not finished by their due date (shelved 2026-12-09; questions parked until Mully returns to it)

- Today (v1.1): the card turns red and its bar reads "Overdue: X left". It stays in the list, keeps tracking progress,
  and becomes Complete if the target is reached later.
- **QO1.** What should happen when the due date passes? Options: keep it as overdue (as now); offer **Extend** with a
  suggested new date based on your recent pace; **Mark as missed** and move it to an archive; or a prompt with all three.
- **QO2.** Should overdue goals keep counting progress until you act on them?
- **QO3.** A reminder the day before the due date, and/or when it becomes overdue (chat message)?
- **QO4.** Keep a record of missed goals (e.g. a "Missed" section or count), or just remove them?

### Favourites and manual ordering (new, 2026-12-08)

- Star a task as a **favourite**: it moves to the top of the list and gets a **gold outline**.
- Gold now means favourite, so custom goals that are **ahead** no longer get a gold outline; they keep their normal colour.
  *(Changes v1, which outlines ahead goals in gold.)*
- **Up/down arrows** on each task move it among the others. The manual order resets every day at midnight.
  *(v1 has Move up/down in the right-click menu, and that order is saved permanently, so v1 changes here too.)*
- Default order (and after each midnight reset): **favourites, daily tasks, behind tasks, soonest due date, done tasks at the bottom.**
- Arrows move a task only within its group.
- A favourite that's done for today drops to the bottom like other done tasks.
- The ahead adjustment text "(-30k)" is **green and bold** (changed from white bold on 2026-12-08). Behind "(+10k)" stays red.

### 1. Streak calendar for continuous dailies (bird houses, herb runs, Kingdom)

- Player sets the daily amount, same as custom goals: e.g. 1 or 5 herb runs, N KC, N XP per day.
- No grace days. A **streak saver** is earned for each full week (7 days in a row) completed for that task.
- Manual "done" entry for days completed on mobile (honour system, not a competition).
- View: last 7 days as a strip; an arrow expands to the last 4 weeks (not a full calendar).
- At most **1** streak saver banked. It is **not** used automatically, because the player may still tick a missed day manually.
- Manual entry allowed for today and the **3 previous days** only.
- The player sets what a run is: "a run = N patches / bird houses".
- A streak day resets at local midnight, except tasks tied to an in-game timer (Kingdom, Zaff, Bert...), which follow the game reset.
- The streak saver is applied manually by the player to a missed day.
- Custom (due-date) goals never have streaks: their daily amount keeps changing until the due date.
- **Confirmed:** every repeating daily task is a streak task: herb/bird house runs,
  "N KC a day", "N XP a day" and the game dailies. All of them get the streak strip, the saver and the 3-day manual entry.
  Custom goals get none of these; progress made on mobile is picked up automatically at the next login
  (XP, Tithe points, items), and KC by the next kill message or "Set current KC".

### 2. Tears of Guthix skill reminder

- Player picks the skill they want ToG to train. The panel lists every skill with less XP than it, with the XP gap.
- No automatic tasks. A **"Create a task?"** button turns a gap into a custom goal with its end date at the next ToG visit.
- Game rules (OSRS Wiki): ToG is a per-player timer, playable 7 days after your last visit, and only if you've
  gained 100k total XP or 1 quest point since then. XP goes to the skill with the least XP (ties go by skill order).
- Last visit is detected automatically when ToG is played with RuneLite on; the date can be typed in once to start.
- Warn when the 100k XP / 1 QP condition isn't met yet.
- "Create a task?" target: just enough XP to pass the chosen skill (+1 XP), no buffer. Players can add their own.

### 3. Small in-game overlay with an icon per task

- Icons come from the game (item, skill, boss icons).
- Each task: icon with a small progress bar underneath for **today's** amount, using the behind/ahead bar rules above.
- Shown until today's amount is done; returns at that task's reset.
- **A box per task.** Each task in the side panel has a toggle to show it on the overlay, and a toggle to hide it once done.
- "Done for today": behind tasks when original + (+xx) is reached; **ahead tasks when the original amount is reached**
  (the full bar), not the lower minimum. *v1 marks ahead tasks done at the lower amount, so v1 needs this change.*
- Always shown for now (no hiding in combat or areas).
- Side panel: a task that is done for today turns grey and shows only its title. The arrow still expands it for details.
- Done tasks move to the bottom of the list.

### 4. Gathering item counts (white berries, monster drops, ground spawns)

- Any source counts: shops, drops, skilling, ground items, GIM group storage, GE, trades.
- Counted by the item's **bank** count, not the inventory, so bank withdrawals never count and a drop + pickup can't
  be counted twice. Progress = bank count now minus bank count at creation.
- **"Include current"** toggle at creation: 27 scales banked, goal 500: on shows 27/500, off shows 0/500.
- Taking tracked items out of the bank lowers the count when the bank closes.
- Count = **bank + inventory + equipment**. A withdrawal only moves items from bank to inventory, so it never changes the total.
  The bank count is remembered from the last time the bank was open.
- Noted and unnoted forms count together.
- Seed vault, looting bag and POH storage only count once the items are in the bank.
- Side effect to be aware of: dropping, using or selling items from the inventory lowers the count (the same as taking them out of the bank).
- Count = bank + inventory + **worn equipment**.
- Until the bank is opened after creating the goal, the card says "Open your bank to start".
- Leagues tracker: **not needed.** RuneLite tells plugins exactly what is in your bank each time it opens or changes, which is
  all this design needs. RuneLite's own Bank and Loot Tracker plugins (BSD licensed) are better references. A Leagues tracker
  would only have helped with live counting, which bank + inventory now covers, and even then its license decides whether code can be used.

## Suggested release order (not started)

Each step is a separate, smaller Plugin Hub update, which also reviews faster.

1. **v1** (written): superseded by 1.1.
2. **v1.1 Cards and history** (BUILT 2026-12-08, first public release once tested): collapsible cards, today bar with behind/ahead markers, the
   "done for today" rule and grey done cards at the bottom, favourites and daily up/down ordering, per-day history (1 year), "xx d left" and the daily bar chart. Everything below builds on this.
3. **v1.2 Overlay**: one icon box per task with today's bar, plus the side panel toggles. Small, reuses the 1.1 bar.
4. **v1.3 Tears of Guthix**: skill gap list, visit detection, eligibility warning, "Create a task?". Small and standalone.
5. **v1.4 Streaks**: streak strip / 4-week view, streak saver, 3-day manual entry, herb patch and bird house run detection
   (the run detection is the biggest part).
6. **v1.5 Gathering counts**: item goals from bank + inventory, "Include current". A new data source, so it goes last.
