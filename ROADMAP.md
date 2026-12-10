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
  ahead = green outline and **green bold** "(-xx)", favorites = gold outline, done for today / completed = dark grey.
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

## Before the first Plugin Hub submission (added 2026-12-09)

### Release process (decided by Mully 2026-12-09)
Every version goes through the same steps:
1. Build the new version (e.g. 1.2.1) and test it internally.
2. Once it's tested, do a **code clean-up / consolidation** pass, release it as the next number (1.2.2) and test it again.
3. Release that publicly, or make another fix version (1.2.3) first if testing finds errors.
Status: first clean-up pass done as **1.1.4** (2026-12-09), on top of 1.1.3:
- Saving, loading, backups and import/export moved out of GoalTracker into their own class, `data/GoalStore`
  (GoalTracker went from 1,268 to about 1,000 lines).
- The panel's "..." menu (export / import / restore) moved into `ui/DataMenu`.
- Shared wording (units, amounts, "Mining XP", skill names) moved into `util/GoalText`, used by the cards and the form.
- Removed unused code (an unused "automatic" flag on SourceType, an unused kill-count formatter) and unused imports.
- No behaviour changes: all tests (41), the data-safety simulation, the tracker simulation and a pixel-identical
  panel preview match 1.1.3.
- **1.1.5 (fix from testing 1.1.4):** Barrows KC wasn't picked up from `!kc` / the logs because RuneLite stores it
  as "barrows chests"; The Leviathan and The Whisperer had the same problem ("leviathan", "whisperer"). Boss names
  now match ignoring a leading "The" and a trailing "chest(s)", the remembered-KC lookup tries those spellings, and
  waiting KC goals check the remembered KC again at login. 43 tests.
- **1.1.6 (Mully's requests from testing 1.1.5):**
  - Boss KC goals with a due date are now **kills to get** ("Zulrah +50 KC"): target = KC when created + the
    number typed (same as XP gains). If the KC isn't known yet, the goal waits and counts from the first KC seen.
    KC goals made before 1.1.6 keep their total target.
  - Daily right-click: **Mark complete for today** / **Undo complete for today** (stored as `manualDoneDay`, counts
    for that day only and is saved in the history), plus a separate **Archive (stop repeating)...** with a confirm,
    replacing "Mark as finished". This is the daily half of shelved item 12.
  - Cards in "Completed today" that are ahead (ahead at day start, or ahead after today's extra) get a faint green
    tint (7% instead of the usual 14%). New `DailyPlan.aheadAfterToday`.
  - "Favourite" is "Favorite" everywhere in the code and panel. The saved field name (`favourite`) and config key
    (`favouriteColour`) stay the same so existing stars and colours carry over.
  - 45 tests.

### Code clean-up and consolidation
- Goal: a plugin that's quick to review. Reviewers are overloaded, so smaller, tidier code gets approved faster.
- Remove leftovers and duplication (e.g. amount/unit formatting repeated in the card and editor), keep classes short
  and single-purpose, consistent naming, comments only where they explain *why*, no unused config or code paths.
- Keep the total size down: no extra libraries, no features hidden behind unfinished toggles.
- Re-run all tests and a full in-game check after the clean-up.

### Protecting players' data across updates: built in 1.1.2 (2026-12-09)
- Saved data lives in RuneLite's own settings under the config group `steadygoals`, per account. Keys `goals` and
  `dayOrder` are unchanged since 1.1, so updates keep existing goals.
- **Format version:** new key `dataVersion` (missing = version 0, the 1.1/1.1.1 format). `SaveCodec.CURRENT_VERSION` is 1.
  When the goal format changes, bump it and add a step to `SaveCodec.upgrade`. Older saves are copied to
  `backupBeforeUpgrade` before upgrading.
- **Never overwrite unreadable data:**
  - Goals are read one at a time, so one damaged goal doesn't lose the rest. Damaged goals are left out, the original
    text goes to `backupUnreadable`, and a dismissable warning is shown.
  - If nothing can be read: nothing is ever saved over it. A red warning offers Export (the original text, untouched),
    Restore a backup, or Start fresh (the original is still kept).
  - Data from a newer plugin version (or an unreadable version number) is shown read-only and never saved over.
- **Automatic backups:** before the first save of each local day (`backupDaily`), before an import or restore
  (`backupBeforeImport`), and before an upgrade. Restored from **... > Restore a backup...**; a restore can itself be undone.
- **Export / Import:** **... > Export goals to file...** writes a `.json` file
  (`{plugin, version, savedAt, goals, dayOrder}`). Import accepts that or a bare goal list, refuses files from newer
  versions, and asks **Add to my goals** (skips goals already there, by id) or **Replace my goals** (backed up first).
- Loading still ignores unknown fields and fills missing ones with defaults.
- **Before each release:** `SaveCodecTest` loads `src/test/resources/com/steadygoals/data/save-v0-plugin-1.1.1.json`
  (goals exactly as 1.1.1 saved them). Add a fixture for each release that changes the format, and also load real
  saved goals from the previous version in the test client.


## v1.1.1: changes from Mully's first test run (built 2026-12-09)

- Due-date goals take **number of days or a due date** (calendar picker); each updates the other. **Start tomorrow?** checkbox:
  nothing is due on the creation day and gains made that day don't count.
- **Views:** By group (collapsible Favorites / Daily / Custom / Completed today; arrows move within a group) and
  Unlocked (one list, arrows move anything except done tasks, which stay in a "Completed today" group at the bottom,
  collapsed by default). Each day starts from the chosen sort.
- **Sort button:** Recommended (favorites, dailies, behind, due soonest), Due soonest, Name, Newest, Oldest.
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
- **Nicer cards: first pass built in 1.1.3 (2026-12-09),** modelled on the Leagues Tasks Tracker list Mully shared:
  icon column on the left, bold title, grey wrapping description ("Mining XP, due Sat Dec 12"), rounded corners,
  soft top-to-bottom shading, a faint tint for behind / ahead / favorite, hover highlight, flat underlined tabs.
  The expand arrow was removed: clicking the icon, title or description expands. Done cards stay title-only with a faded icon.
  - **Icons** (pulled forward from the overlay idea): defaults are the skill icon, the boss's hiscore icon,
    an item for game dailies (battlestaff, bucket of sand, ...) and for NMZ / Giants' Foundry points, the Farming /
    Slayer skill icon for Tithe / Slayer points, and the plugin icon for manual goals. **Change...** in the goal form
    picks any skill, any hiscore boss, or an item by name (tradeable items only, from RuneLite's item search), or
    **Use default**. Saved on the goal as `icon` text (`skill:MINING`, `boss:VORKATH`, `item:1391`); a new optional
    field, so no save-format version bump was needed and older saves just show defaults.
  - Possible next passes (not planned yet): untradeable item search, icon on the in-game overlay (1.2).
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

### Goals not finished by their due date (shelved 2026-12-09; re-raised by Mully, needs answers to QO1-4 before building)

- Today (v1.1): the card turns red and its bar reads "Overdue: X left". It stays in the list, keeps tracking progress,
  and becomes Complete if the target is reached later.
- **QO1.** What should happen when the due date passes? Options: keep it as overdue (as now); offer **Extend** with a
  suggested new date based on your recent pace; **Mark as missed** and move it to an archive; or a prompt with all three.
- **QO2.** Should overdue goals keep counting progress until you act on them?
- **QO3.** A reminder the day before the due date, and/or when it becomes overdue (chat message)?
- **QO4.** Keep a record of missed goals (e.g. a "Missed" section or count), or just remove them?

### Favorites and manual ordering (new, 2026-12-08)

- Star a task as a **favorite**: it moves to the top of the list and gets a **gold outline**.
- Gold now means favorite, so custom goals that are **ahead** no longer get a gold outline; they keep their normal colour.
  *(Changes v1, which outlines ahead goals in gold.)*
- **Up/down arrows** on each task move it among the others. The manual order resets every day at midnight.
  *(v1 has Move up/down in the right-click menu, and that order is saved permanently, so v1 changes here too.)*
- Default order (and after each midnight reset): **favorites, daily tasks, behind tasks, soonest due date, done tasks at the bottom.**
- Arrows move a task only within its group.
- A favorite that's done for today drops to the bottom like other done tasks.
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

### 5. Quest goals with skill requirements (added by Mully 2026-12-09, shelved)
- A goal type for completing a quest, optionally with goals for its skill requirements grouped with it (e.g. "Dragon Slayer II"
  plus a goal for each skill level needed).
- **Changed 2026-12-09:** no sub-tasks. A quest becomes a custom group with the quest goal requiring its skill goals (item 8).
- RuneLite can read each quest's state (not started / in progress / finished), so the quest goal could complete itself.
- Open questions:
  - **QQ1** Should the requirement goals be added automatically from the quest's requirements (needs a requirements table kept up
    to date with game updates), or picked by hand from a list of skills, or both (auto-filled, then editable)?
  - **QQ2** Answered by item 8: each requirement goal has its own due date and daily amount. (Was: share the quest's due date and split the work
    evenly?)
  - **QQ3** Should requirements you already meet be hidden, shown as done, or left out entirely? Count boostable levels
    as met?
  - **QQ4** Besides skills, should other requirements be goals too (other quests, quest points, items), or skills only?
  - **QQ5** Where do quest goals sit in the list: their own "Quests" group, or under Custom?

### 6. More points to track (added by Mully 2026-12-09, shelved)
- **Magic Training Arena (MTA) points:** one goal covering all four point types (Telekinetic, Alchemist, Enchantment,
  Graveyard), as a custom group of four point goals, one per type (item 8).
  - The game keeps these points, but it isn't confirmed yet that the client can read all four at any time; they may only
    be readable from the points display inside the arena. Needs checking in the test client before promising automatic
    tracking.
  - **QM1** Is the goal "reach X of each type" (e.g. enough for an Infinity set) or one target per type set separately?
  - **QM2** (now covered by item 11, rewards) Would a preset be useful, e.g. "Points for: Master wand / Infinity robes / Bones to peaches", filling in the
    four amounts for you?
- **Combat Achievement points** as a new entry under "Minigame / reward points". RuneLite has a readable value for the
  total (varbit `CA_POINTS`), so it would update automatically like Slayer points. Small change.
  - **QC1** Total CA points only, or also number of tasks done per tier (Easy ... Grandmaster)?
### 6b. Achievement Diaries (added by Mully 2026-12-09, shelved)
- **Achievement Diaries** as a goal type. The game has a "complete" flag per diary and tier (e.g. Ardougne Hard), so
  completion can be detected automatically. Individual diary *tasks* aren't all readable, so progress inside a tier
  would be manual or based on skill requirements.
  - **QD1** One goal per diary tier (e.g. "Ardougne Hard by Jan 5"), done when the game says it's complete?
  - **QD2** Should diary skill requirements be added automatically as grouped prerequisite goals, like quests (items 5 and 8)?
### 6c. Drops (added by Mully 2026-12-09, shelved)
- **Drops** as a goal type, e.g. "get a Dragon warhammer" or "10 Zulrah scales drops". RuneLite announces loot from
  NPCs and raids, which a plugin can listen to.
  - **QDr1** Count a specific item (one drop or a total quantity), or "any drop from the collection log"?
  - **QDr2** Should drops count only from kills while RuneLite is running, or also read the collection log when it's
    opened (catches items received before the goal existed)?
  - **QDr3** How does this relate to item 4 (gathering counts by bank)? Same goal type, or separate?

### 7. Home page and filters (added by Mully 2026-12-09, shelved; redesigned 2026-12-09)
- **One fully customisable Home page** replaces By group / Unlocked. **No Grouped toggle** (removed by Mully): you
  arrange tasks yourself and use the filter to narrow the list.
- **Remove the Sort button** (decided): order is set by moving tasks yourself (drag and drop, item 8).
- **Remember task positions day over day** on Home (today the arrow moves reset at midnight).
  - **QV2** Where do brand-new tasks go: top or bottom of Home?
- **Collapsible sections at the bottom of Home:** **Completed** (as now) and **Locked** (tasks waiting on
  prerequisites, item 8).
- **Filter button** to narrow Home by what's tracked (skill, boss, minigame points, game daily, manual), by custom
  group, favorites, and long-term.
  - **QF1** Should the filter be remembered after closing RuneLite, or reset each session?
  - **QF2** Filter only, or also a search box like the Leagues tracker?
- **"Long-term"** for goals due more than 3 days out.
  - Claude's view: work it out automatically from the due date and offer it as a filter option, with the cut-off as a
    setting (default 3 days), rather than a tag you set by hand.
  - **QL1** Automatic (Claude's suggestion) or a tag you set yourself?

### 8. Custom groups, prerequisites and drag and drop (added by Mully 2026-12-09, shelved; redesigned 2026-12-09)
**Decided: no parent/sub-task layering.** Player-made groups plus prerequisites instead. Each goal keeps its own
target and due date. Right-click Move to top / bottom stays.

- **Custom groups:** the player creates named groups, e.g. "Recipe for Disaster - Awowegi", and adds goals to them
  (e.g. "70 Cooking"). Each goal is in **at most one** group.
  - **A tab per group** (next to Goals / Archive) shows just that group's tasks together for viewing and editing,
    with a summary such as **"2 / 5 done"** (QG6: yes).
  - On Home, a goal's **group name shows on its card without expanding it** (e.g. on the grey description line).
  - **Deleting a group deletes its tasks**, after a pop-up warning that says so (QG5; may be revisited).
  - A goal can be moved out of its group to stand alone again.
- **Prerequisites:** an optional "requires" link from one goal to other goals (e.g. the quest goal requires
  "70 Cooking").
  - Until everything it requires is done, a goal is **Locked**: greyed out and moved to the **Locked** section of
    Home. It **doesn't track progress while locked** (QG3: you can't make progress on a goal before its prerequisites
    are done, which is the point of a prerequisite).
  - When its prerequisites are done it unlocks and moves back to its place on Home. Nothing completes automatically;
    the quest goal still needs the quest finished.
- **Drag and drop instead of the ▲▼ arrows:** drag a card between others to move it; drop it on a group's tab to add
  it to that group.
- **Feasible?** Yes: the side panel is ordinary Java Swing, so the plugin can handle press / drag / release itself, and
  it touches nothing in the game, so it's fine for the Plugin Hub. To get right: telling a click (expand) from a
  drag, scrolling while dragging, and clear drop targets. Medium-sized; best built together with the Home page (item 7).
- Uses so far: quests (item 5: a group per quest, the quest goal requiring its skill goals), diaries (6b), and
  **MTA** (6: a group of four point goals, one per point type).
- Answered / removed: QG1 (built-in grouping removed), QG2 (done tasks go to Completed on Home; see QG8),
  QG3 (no progress while locked), QG5 (delete with warning), QG6 (yes, "2 / 5 done").
- **QG4 (provisional, Mully 2026-12-09; revisit when building):** each goal is its own goal, and prerequisites are
  separate per goal. Example: if a group needs "55 Woodcutting" and you already have a "60 Woodcutting" task, they're
  two separate tasks and two separate prerequisites; nothing is merged or shared automatically.
- **QG7 answered:** when a locked goal unlocks, its due date stays the same (for now).
- **QG8 answered:** yes, a group's tab has its own Completed and Locked sections, like Home.
- **QG9 answered:** yes, use a drop-down instead of tabs when there are many groups, sorted A to Z.
- **QG10 answered:** locked goals can still be edited and moved.
- **Whole group as a prerequisite (shelved option, provisional design; corrected by Mully 2026-12-09):**
  - A goal can require other goals **and/or a whole group** (QG14: yes). A group counts as done when all its goals are
    done (archived goals count as done, QG13).
  - **A lock applies only to the goal that has the prerequisite.** Other goals in the same group keep tracking
    progress. Example: the "RFD - Final Battle" group has a "175 Quest Points" goal and an "RFD - Final Battle"
    quest goal. The quest goal requires the "RFD - Awowegei" group and the 175 QP goal, so it's Locked; the 175 QP goal
    has no prerequisite, so it keeps making progress.
  - **QG11 answered:** the form refuses a link that would make a loop (A needs B, B needs A, or longer) and says why.
  - **QG12 answered:** adding a goal to a group that was done makes it count as not done again, so goals that require
    that group lock again until it's done.
  - **QG13 answered:** archived goals count as done. (Confirmed: completed goals go to "Completed today", then move
    to the Archive the next day, which is how 1.1.1 already works.)
  - **QG15 answered: goal by goal, no group shortcut.** Example: Desert Treasure II's skill goals don't need
    "RFD - Awowegei", so requirements are always set on each goal that needs them.

### 9. Automatic prerequisites for quest goals (added by Mully 2026-12-09, shelved)
- When a player adds a quest goal (e.g. Desert Treasure II), the plugin works out every requirement they're still
  missing (skill levels, other quests, quest points) and adds those as goals, set as prerequisites of the quest goal.
  Requirements already met aren't added.
- **Feasible? Yes, with a requirements table we keep up to date.**
  - What RuneLite gives us: whether each quest is not started / in progress / finished, quest points, and skill levels.
    It does **not** include what each quest requires.
  - Where requirement data can come from: the **Quest Helper** plugin lists every quest's requirements in its code
    (e.g. DT2: Desert Treasure, Secrets of the North, Enakhra's Lament, ..., 75 Magic, 75 Firemaking, 70 Thieving, ...).
    Its licence is **BSD 2-Clause**, the same as ours, so we may reuse that data as long as we keep its copyright
    notice. We can't call Quest Helper while it runs (plugins can't depend on each other), so we'd copy the data
    into a small table inside Steady Goals.
  - The OSRS Wiki also has requirements, but its licence (non-commercial, share-alike) is a poor fit, and the plugin
    shouldn't look things up online, so Quest Helper's data is the better source.
  - Cost: the table has to be updated when Jagex releases or changes quests, i.e. a plugin update each time.
    Diaries (6b) could use the same approach later (Quest Helper covers them too).
- **Answered by Mully 2026-12-09:**
  - **QA1: add the whole chain.** Any added prerequisite that has missing prerequisites of its own gets its **own
    auto-created group** with them. Example: setting DT2 as a goal when Desert Treasure I still has missing requirements
    also creates a "Desert Treasure I" group.
  - **QA2: yes**, the quest goal and its added goals go in a group named after the quest.
  - **QA3: added goals start with no due date** (in Future, item 10).
- Questions:
  - **QA4** Levels that can be boosted (Quest Helper marks them): add them anyway, add them marked "boostable", or skip?
  - **QA5** Item requirements (e.g. "bring a dragon dagger"): skip for now? Claude suggests skip; they aren't really goals.
  - **QA7** Where does the DT1 quest goal itself live: in the DT1 group (with its requirements), with DT2 still requiring
    it from there? (Claude suggests yes, since a goal is in only one group.)
  - **QA8 answered:** an identical requirement (e.g. 60 Construction for two quests) is added once and shared; different
    levels (58 vs 60 Construction) are separate goals.
  - **QA6** If the player already has a matching goal (e.g. "60 Woodcutting" when the quest needs 55), still add a
    separate goal, per QG4? (Probably yes, to stay consistent.)

### 10. Goals with no due date: "Future" (added by Mully 2026-12-09, shelved)
- **Every new goal starts with no due date** by default, including ones the player adds by hand, so they can plan
  without being "under the gun". Undated goals go in a collapsible **Future** section on Home, like Locked and Completed
  today. Giving one a due date moves it onto Home.
- **Future goals still track overall progress** (e.g. 40k / 500k XP) without a "today" bar, because a player may be
  working toward a goal without realising it.
- **Setting a due date restarts an XP or level goal from today's amount.** Example: a goal at 40k / 500k XP gets a
  46-day due date; it becomes 0 / 460k XP at 10k a day.
- Questions:
  - **QFu2** If a goal is both Locked and undated, which section wins: Locked or Future? (Claude suggests Locked.)
  - **QFu3** Daily tasks repeat every day, so they'd never be in Future. OK?
  - **QFu4** Section order at the bottom of Home: Future, Locked, then Completed today?
  - **QFu5 answered:** setting a due date restarts every kind of goal (XP, level, KC, points, manual) from today's amount.
  - **QFu6 answered:** yes, a goal's date can be removed to send it back to Future. Still to decide when building:
    does its overall progress then show from the original starting point again?
  - **QFu7** The add form currently asks for days / a due date. It would default to "No due date" with the date as
    an option. OK?

### 11. Track toward a minigame reward instead of a point total (added by Mully 2026-12-09, shelved)
- When adding a points goal, the player can pick a **reward** (e.g. Tithe Farm: Farmer's jacket; Nightmare Zone: Imbue
  ring; Slayer: Slayer helmet unlock) instead of typing a number. The target becomes that reward's cost, and the goal
  is named and iconed after it.
- **MTA rewards** cost four point types (e.g. Master wand), so picking one creates a **group of up to four point goals**
  (item 8), one per type it costs. This replaces QM2's "preset" idea.
- **Feasible? Yes.** The plugin already reads the point balances; it only needs a built-in list of rewards and their
  costs per minigame. Costs are plain facts, so we type the list ourselves (no licence issue).
- Upkeep: when Jagex adds or changes rewards or prices, the list needs a plugin update.
- Questions:
- **Answered by Mully 2026-12-09:**
  - **QR1: yes**, the goal aims for the current balance to reach the cost; spending points elsewhere makes it go back.
  - **QR2: yes, one goal can cover several rewards** (e.g. the whole Farmer's outfit). **Approved:** the goal lists each
    piece **with its price**, and each can be ticked **"bought"**, by hand or automatically
    from the collection log where the game records it. Ticked pieces drop out of the target, so the target is the cost
    of the pieces still to buy, compared with the current balance. Buying the hat lowers both the balance and the
    target by the same amount, so the goal doesn't go backwards.
  - **QR4 (changed by Mully 2026-12-09): a reward goal is complete when it's bought, not when the points are reached.**
    "Bought" is ticked by hand, or detected from the collection log where the game records it. This applies to single
    and multi-piece goals.
- Questions:
  - **QR3** Which minigames first: Tithe Farm, MTA, Nightmare Zone, Slayer, Giants' Foundry? (Only ones whose points the
    client can read can be automatic, see item 6 for MTA.)
  - **QR5 answered:** a multi-piece goal is complete when every piece is bought.
  - **QR6 answered: yes.** When the balance covers a piece not yet bought, the card says so, e.g. "Can afford: Farmer's hat".

### 12. Manual "Mark complete" on any goal (added by Mully 2026-12-09, shelved)
- Right-click any goal > **Mark complete**: an override for when the plugin can't see something finished (e.g. a reward
  bought, a task done while RuneLite was closed). It then behaves like any completed goal (Completed today, then the
  Archive the next day).
- Questions:
  - **QMC1** Should there be an "Undo / mark not complete" too, e.g. from the Archive's Restore?
  - **QMC2 answered:** on a daily task it means done for today only (it resets tomorrow). "Mark as finished" still stops
    it repeating.
  - **QMC3 answered:** yes, a manually completed goal counts as done for prerequisites.

## Suggested release order (not started)

Each step is a separate, smaller Plugin Hub update, which also reviews faster.

1. **v1** (written): superseded by 1.1.
1b. **v1.1.x**: test 1.1.1 in normal play, fix bugs, then the clean-up and data-safety work above, then submit to the Plugin Hub.
2. **v1.1 Cards and history** (BUILT 2026-12-08, first public release once tested): collapsible cards, today bar with behind/ahead markers, the
   "done for today" rule and grey done cards at the bottom, favorites and daily up/down ordering, per-day history (1 year), "xx d left" and the daily bar chart. Everything below builds on this.
3. **v1.2 Overlay**: one icon box per task with today's bar, plus the side panel toggles. Small, reuses the 1.1 bar.
4. **v1.3 Tears of Guthix**: skill gap list, visit detection, eligibility warning, "Create a task?". Small and standalone.
5. **v1.4 Streaks**: streak strip / 4-week view, streak saver, 3-day manual entry, herb patch and bird house run detection
   (the run detection is the biggest part).
6. **v1.5 Gathering counts**: item goals from bank + inventory, "Include current". A new data source, so it goes last.
