# Steady Goals: tests by version (newest first)

Every test, under the version it was added in (and the version it was done in). Open tests are listed in GUIDE.md.

## 1.4.4 (6 tests, 6 open)

From the 1.4.3 test: no leftover bits between the level quick picks (B21), no progress bar for goals already done for today (B22), the expanded card's overall bar in the rounded style, pop-up sizes drawn at their real size (sharp text), and smoother text on the bars. Replace the whole **src** folder as usual.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| T200 | 1.4.4 | — | Look at the text on the card bars at your usual window size | The text on the bars is smoother. Plain card text and in-game overlay text can still look grainy if Windows display scaling isn't 100% or 200%, or with Stretched mode on (see the 1.4.4 notes) |
| T199 | 1.4.4 | — | Set **Pop-up size** to Medium, then Small, and finish a goal for today each time | The smaller pop-ups are drawn at their real size: the text is as sharp as on Large (long names are cut with "...") |
| T198 | 1.4.4 | — | Open (expand) the card of a multi-day goal with progress | The overall bar is rounded like the other bars, with a tick for each planned day and the white mark on today's |
| T197 | 1.4.4 | — | Finish today's amount on a skill goal, then keep training that skill | No progress bar shows for it once it's done for today (if another goal for that skill isn't done yet, that one shows) |
| T196 | 1.4.4 | — | **+ Add goal**: pick Skill XP, then switch **Tracks** to Skill level, One-time | Only the four chips +1 lvl, +3 lvls, +5 lvls, +10 lvls show, with nothing left over between them (B21) |
| T187 | 1.4.2 | — | **+ Add goal** > Skill level, One-time, pick a skill, click **+1 lvl**, **+3 lvls**, **+5 lvls**, **+10 lvls** (all four show in 1.4.3) | The target level becomes your current level plus that many (never above 99) |


## 1.4.3 (12 tests, 2 open)

From the 1.4.2 test: **Pop-up size** setting, **Overlay box size** (renamed), all four skill level quick picks, progress bars for KC and points too (stacked, the goal closest to done for today first), and a choice between **Change goal amount** and **Reset goal** when you edit a goal you've made progress on. Replace the whole **src** folder as usual (XpGoalOverlay.java is gone: it's now ProgressBarsOverlay.java).

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T195~~ | ~~1.4.3~~ | ~~1.4.3~~ | ~~Edit a goal you've made progress on (e.g. 100k into 500k XP): change the amount to 200k and Save, pick **Change goal amount**. Edit it again and pick **Reset goal**~~ | ~~You're asked which you want. Change goal amount keeps your progress (100k / 200k); Reset goal starts again from today (0 / 200k). Cancel goes back to the form. Changing only the name or icon doesn't ask~~ |
| T194 | 1.4.3 | — | Get a kill on a boss you have a KC goal for (or earn points for a points goal), and gain XP in a skill with a goal soon after | A bar shows for each, stacked below each other (up to 3). The setting is now called **Progress bars**. Logging in doesn't pop up bars for progress made elsewhere |
| ~~T193~~ | ~~1.4.3~~ | ~~1.4.3~~ | ~~Have two goals for the same skill (e.g. two Woodcutting goals), then gain XP in it~~ | ~~The bar shows the goal closest to done for today; if they are level, the one due sooner. Goals already done for today come last~~ |
| ~~T192~~ | ~~1.4.3~~ | ~~1.4.3~~ | ~~RuneLite settings > Steady Goals > Overlay and pop-ups: set **Pop-up size** to Medium, then Small, and finish a goal for today each time~~ | ~~The pop-up gets smaller with each step (Large is the 1.4.2 size). The box setting is now called **Overlay box size**~~ |
| T187 | 1.4.2 | — | **+ Add goal** > Skill level, One-time, pick a skill, click **+1 lvl**, **+3 lvls**, **+5 lvls**, **+10 lvls** (all four show in 1.4.3) | The target level becomes your current level plus that many (never above 99) |
| ~~T183~~ | ~~1.4.2~~ | ~~1.4.3~~ | ~~Finish today's amount on a daily (or right-click it > **Mark complete for today**) while the overlay shows it~~ | ~~Its box disappears from the overlay once it's done. Right-click a card > **Keep on overlay once done** keeps that goal's box (with a green check) after it's done (replaces "Hide on overlay once done")~~ |
| ~~T177~~ | ~~1.4.1~~ | ~~1.4.3~~ | ~~A multi-day goal that is done for today, card closed (S34)~~ | ~~The bar is split into the planned days with evenly spaced black ticks (a 3-day goal has 2), and a white mark on the tick for the end of today. The fill shows how far past today's mark you are~~ |
| ~~T173~~ | ~~1.4.1~~ | ~~1.4.3~~ | ~~Finish today's amount on a goal, then finish a whole goal (Mark complete works too)~~ | ~~A small card slides out from the middle of the left edge, its ring fills (green "Done for today", gold "Goal complete!"), then it slides back after about 4 seconds. Setting **Pop-ups** chooses which ones show~~ |
| ~~T165~~ | ~~1.3.6~~ | ~~1.4.3~~ | ~~With a Miscellania approval goal, after the game reset (00:00 UTC) go to Miscellania when approval is already 100% and stay a minute~~ | ~~The goal is done for today even though the approval didn't change (B14)~~ |
| ~~T127~~ | ~~1.3.1~~ | ~~1.4.3~~ | ~~**B1**: finish a daily task, switch to another account and back~~ | ~~The finished task stays finished (it doesn't flash back to not done)~~ |
| ~~T32~~ | ~~1.1.5~~ | ~~1.4.3~~ | ~~Boss KC goals for bosses with different names (Barrows, The Leviathan, The Whisperer) and other bosses~~ | ~~The KC is picked up from kill messages, `!kc` and the Boss Kill Log~~ |
| ~~T18~~ | ~~1.1.1~~ | ~~1.4.3~~ | ~~Add **Boss KC** goal, then open the in-game Adventure Log > Boss Kill Log (or type `!kc Barrows`)~~ | ~~KC fills in automatically if RuneLite knows it (needs RuneLite's Chat Commands plugin on)~~ |


## 1.4.2 (15 tests, 1 open)

Fixes from the 1.4.1 test: pop-ups now show (B19), done goals hide from the overlay unless you tick **Keep on overlay once done**, smaller shaded overlay boxes, a thinner bar under the XP drops, smoother card edges, skill level quick picks, the ToG countdown on the game reset, and new settings **Overlay size** and **Pop-up time** plus the due date in the overlay hover. Replace the whole **src** folder as usual.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T191~~ | ~~1.4.2~~ | ~~1.4.2~~ | ~~Hover an overlay box of a goal with a due date, and one that is overdue (e.g. a favorite)~~ | ~~The hover shows "Due Sat Dec 19" or "Overdue since ..." under the progress line. Dailies and goals without a due date show no date~~ |
| ~~T190~~ | ~~1.4.2~~ | ~~1.4.2~~ | ~~Set **Pop-up time** to 8 seconds, then finish a goal for today~~ | ~~The pop-up stays about 8 seconds before sliding back (2 to 10 seconds allowed)~~ |
| ~~T189~~ | ~~1.4.2~~ | ~~1.4.2~~ | ~~RuneLite settings > Steady Goals > **Overlay size**: try Large, Medium and Small~~ | ~~Large is the new 1.4.2 size; Medium and Small make the boxes, icons and bars smaller~~ |
| ~~T188~~ | ~~1.4.2~~ | ~~1.4.2~~ | ~~Open the **ToG** tab after a visit~~ | ~~"Next visit" shows the day and time in your own time zone when the game resets (00:00 UTC, e.g. 6 PM Central), with "(N d)" in red; in the last 24 hours it counts hours "(N h)", then "(now!)" in green~~ |
| T187 | 1.4.2 | — | **+ Add goal** > Skill level, One-time, pick a skill, click **+1 lvl**, **+3 lvls**, **+5 lvls**, **+10 lvls** (all four show in 1.4.3) | The target level becomes your current level plus that many (never above 99) |
| ~~T186~~ | ~~1.4.2~~ | ~~1.4.2~~ | ~~Look closely at the cards' rounded corners, the colored stripe and the bars (S9)~~ | ~~Smooth edges, no jagged steps along the curves~~ |
| ~~T185~~ | ~~1.4.2~~ | ~~1.4.2~~ | ~~Gain XP in a skill that has a goal (S28)~~ | ~~The bar under the XP drops is one thin row: the bar with "goal name: today's amount" written on it~~ |
| ~~T184~~ | ~~1.4.2~~ | ~~1.4.2~~ | ~~Look at the overlay boxes with a goal behind, one ahead and one overdue (e.g. make the overdue one a favorite)~~ | ~~Boxes are about a third smaller. Each box takes the card's shade: slight red when behind, stronger red when overdue, slight green when ahead~~ |
| ~~T183~~ | ~~1.4.2~~ | ~~1.4.3~~ | ~~Finish today's amount on a daily (or right-click it > **Mark complete for today**) while the overlay shows it~~ | ~~Its box disappears from the overlay once it's done. Right-click a card > **Keep on overlay once done** keeps that goal's box (with a green check) after it's done (replaces "Hide on overlay once done")~~ |
| ~~T173~~ | ~~1.4.1~~ | ~~1.4.3~~ | ~~Finish today's amount on a goal, then finish a whole goal (Mark complete works too)~~ | ~~A small card slides out from the middle of the left edge, its ring fills (green "Done for today", gold "Goal complete!"), then it slides back after about 4 seconds. Setting **Pop-ups** chooses which ones show~~ |
| ~~T169~~ | ~~1.3.6~~ | ~~1.4.2~~ | ~~Right-click an overdue goal that has had progress in the last 7 days and pick **Suggested extension (due ...)**~~ | ~~The goal starts again from today: what's left becomes the goal, due on the date the menu showed (what's left divided by your average per day over the last 7 days, rounded up). The red overdue shade is gone and the card's bar starts from 0~~ |
| ~~T85~~ | ~~1.2.1-fix3~~ | ~~1.4.2~~ | ~~Switch to another account~~ | ~~Its Last visit isn't set to today by mistake~~ |
| ~~T84~~ | ~~1.2.1-fix3~~ | ~~1.4.2~~ | ~~Walk into Juna's cave and out without playing~~ | ~~Last visit doesn't change~~ |
| ~~T83~~ | ~~1.2.1-fix3~~ | ~~1.4.2~~ | ~~Type a ToG last visit with **Set...**, then play Tears of Guthix~~ | ~~When Juna's XP arrives, Last visit changes to today~~ |
| ~~T65~~ | ~~1.2.1~~ | ~~1.4.2~~ | ~~Visit the Tears of Guthix cave~~ | ~~Last visit updates by itself when you leave. **Set...** lets you type a visit the plugin missed~~ |


## 1.4.1 (15 tests, 1 open)

Version 1.4 starts here: the in-game overlay (style A boxes), the ring pop-up, the skill bar under the XP drops (S28), KC from the collection log page (S33), Restore of missed goals (B18), planned day marks (S34), the new card style (S9 A), modern menus, pop-up windows and form (S10), and the save fix B17. New settings are under RuneLite settings > Steady Goals > **Overlay and pop-ups**. Do the dev branch steps in GUIDE.md and replace the whole **src** folder as usual (there's a new **overlay** folder).

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| T182 | 1.4.1 | — | Add a goal, move cards around within a few seconds, wait 15 seconds, then close RuneLite with IntelliJ's red Stop button and start it again (B17) | The new card order is kept |
| ~~T181~~ | ~~1.4.1~~ | ~~1.4.1~~ | ~~**+ Add goal**: pick Skill XP, click **Daily** and **One-time**, click a quick pick (+100k), type 5 days (S10)~~ | ~~Labels in small capitals, Daily / One-time buttons, quick picks fill the amount, "= 100k XP a day" shows under the due date. Buttons: Cancel (gray) and Add goal (green)~~ |
| ~~T180~~ | ~~1.4.1~~ | ~~1.4.1~~ | ~~Delete a test goal, archive a daily, and set a KC (S10)~~ | ~~Dark pop-up windows with a bold title and buttons that say what they do (Cancel / Delete in red, Cancel / Archive in green). Escape closes them~~ |
| ~~T179~~ | ~~1.4.1~~ | ~~1.4.1~~ | ~~Right-click a card, the **Filter** button, the Groups tab's **...** menu and the top **...** menu (S10)~~ | ~~Dark rounded menus with small icons, the row under the mouse in blue, Delete in red~~ |
| ~~T178~~ | ~~1.4.1~~ | ~~1.4.1~~ | ~~Look at the cards on Home (S9 A)~~ | ~~Rounded cards with no outline and a colored stripe down the left edge for the kind of goal. Rounded bars. Behind = slight red shade, ahead = slight green, overdue = stronger red with a red OVERDUE tag and "since <date>"~~ |
| ~~T177~~ | ~~1.4.1~~ | ~~1.4.3~~ | ~~A multi-day goal that is done for today, card closed (S34)~~ | ~~The bar is split into the planned days with evenly spaced black ticks (a 3-day goal has 2), and a white mark on the tick for the end of today. The fill shows how far past today's mark you are~~ |
| ~~T176~~ | ~~1.4.1~~ | ~~1.4.1~~ | ~~Mark an overdue goal as missed, then in **Archive** > Missed right-click it > **Restore (try again)** (B18)~~ | ~~It comes back starting today with the same amount and number of days it had (e.g. 5 KC in 1 day again), not overdue~~ |
| ~~T175~~ | ~~1.4.1~~ | ~~1.4.1~~ | ~~Open the collection log page of a boss you have a KC goal for (e.g. Wintertodt) after killing it on mobile (S33)~~ | ~~The goal's KC updates to the number shown on the page~~ |
| ~~T174~~ | ~~1.4.1~~ | ~~1.4.1~~ | ~~With a skill XP goal, gain XP in that skill (S28)~~ | ~~A small bar with the goal's name and today's progress shows at the top right (under the XP drops area) for about 8 seconds, then fades. Setting **Skill goal under XP drops** turns it off~~ |
| ~~T173~~ | ~~1.4.1~~ | ~~1.4.3~~ | ~~Finish today's amount on a goal, then finish a whole goal (Mark complete works too)~~ | ~~A small card slides out from the middle of the left edge, its ring fills (green "Done for today", gold "Goal complete!"), then it slides back after about 4 seconds. Setting **Pop-ups** chooses which ones show~~ |
| ~~T172~~ | ~~1.4.1~~ | ~~1.4.1~~ | ~~Right-click a card: tick **Show on overlay** on a goal that isn't showing, and untick it on one that is. Then tick **Hide on overlay once done** on a daily you finish~~ | ~~The card's own choice wins over the setting. The daily's box disappears once it's done for today~~ |
| ~~T171~~ | ~~1.4.1~~ | ~~1.4.1~~ | ~~Change **Overlay shows** to Dailies, then Favorites, then Goals with due dates, then Off~~ | ~~The boxes change to match each setting; Off hides the overlay. Alt+drag moves it~~ |
| ~~T170~~ | ~~1.4.1~~ | ~~1.4.1~~ | ~~Make sure **Overlay shows** (RuneLite settings > Steady Goals > Overlay and pop-ups) is "Dailies & Favorites", then log in~~ | ~~A small box per daily task and favorite at the top left of the game: the goal's icon with today's bar under it, red when behind, green when ahead or done (with a green check). Hover a box for its name and numbers~~ |
| ~~T48~~ | ~~1.2.1~~ | ~~1.4.1~~ | ~~**Mark as missed...**~~ | ~~Asks first, then moves it to **Archive > Missed** (right-click > **Restore (try again)** brings it back)~~ |
| ~~T19~~ | ~~1.1.1~~ | ~~1.4.1~~ | ~~Kill a boss on mobile, then log in with the plugin~~ | ~~The KC updates on your next kill, or when you open the Boss Kill Log or type `!kc` (the game doesn't send KC at login)~~ |


## 1.3.6 (10 tests, 0 open)

Miscellania fix (B14), saving right away so a crash doesn't lose goals (B16), the Notes tab (S31) and the colored ToG visit days (S32). T163 (day marks) carries over. Close RuneLite with the window's X, not IntelliJ's Stop button. Do the dev branch steps in GUIDE.md and replace the whole **src** folder as usual.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T169~~ | ~~1.3.6~~ | ~~1.4.2~~ | ~~Right-click an overdue goal that has had progress in the last 7 days and pick **Suggested extension (due ...)**~~ | ~~The goal starts again from today: what's left becomes the goal, due on the date the menu showed (what's left divided by your average per day over the last 7 days, rounded up). The red overdue shade is gone and the card's bar starts from 0~~ |
| ~~T168~~ | ~~1.3.6~~ | ~~1.3.6~~ | ~~Click the **Notes** tab (second row, next to Goals), type a few lines, switch tabs, then log out and back in~~ | ~~Your text is still there. Another account has its own notes. Gaining XP while typing doesn't interrupt you (S31)~~ |
| ~~T167~~ | ~~1.3.6~~ | ~~1.3.6~~ | ~~Add a test goal, wait about 15 seconds, then close RuneLite with IntelliJ's red Stop button (a forced close) and start it again~~ | ~~The new goal is still there (B16). Normally close RuneLite with the window's X~~ |
| ~~T166~~ | ~~1.3.6~~ | ~~1.3.6~~ | ~~**ToG** tab, before and after the day you can go again~~ | ~~Only the "(2 d)" part of "Next visit: ..." is colored: red while you still have to wait, and "(now!)" in green once you can go (S32)~~ |
| ~~T165~~ | ~~1.3.6~~ | ~~1.4.3~~ | ~~With a Miscellania approval goal, after the game reset (00:00 UTC) go to Miscellania when approval is already 100% and stay a minute~~ | ~~The goal is done for today even though the approval didn't change (B14)~~ |
| ~~T163~~ | ~~1.3.5~~ | ~~1.3.6~~ | ~~Make a goal over several days (e.g. Woodcutting +300k XP, due in 5 days), train past today's amount, then open **Completed today**~~ | ~~The closed card shows the whole goal's bar, e.g. 190k / 300k XP (63%). Thin dark lines mark where each earlier day ended, today's part is brighter, and a thicker white mark shows where you are now (S21)~~ |
| ~~T47~~ | ~~1.2.1~~ | ~~1.3.6~~ | ~~**Rebuild...**, 3 days~~ | ~~What's left spread over 3 days (300k left = 100k a day)~~ |
| ~~T46~~ | ~~1.2.1~~ | ~~1.3.6~~ | ~~**Suggested extension** on a goal with no progress in the last 7 days~~ | ~~Grayed out; hover says "Average daily rate unknown"~~ |
| ~~T45~~ | ~~1.2.1~~ | ~~1.3.6~~ | ~~A goal past its due date (or set one to 1 day and wait a day)~~ | ~~Slight red shade, "overdue". Right-click: **Due tomorrow**, **Suggested extension**, **Rebuild...**, **Mark as missed...**~~ |
| ~~T16~~ | ~~1.1~~ | ~~1.3.6~~ | ~~Gain XP on mobile or another computer, then log in with the plugin~~ | ~~Skill goals catch up straight away and count it for that day~~ |


## 1.3.5 (9 tests, 0 open)

Fixes from your 1.3.4 test (B11, B12, B13), points goals as points to gain (S30), ToG catch-up skills as small cards (S29), day marks on multi-day goals done for today (S21) and the Dailies and Goals tabs (S23). Do the dev branch steps in GUIDE.md and replace the whole **src** folder as usual.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T164~~ | ~~1.3.5~~ | ~~1.3.5~~ | ~~Click the **Dailies** tab, then the **Goals** tab (second row of tabs)~~ | ~~Dailies shows only every-day tasks, Goals only one-time goals, each with the search box but no Filter button. Dragging cards changes the same order as Home (S23)~~ |
| ~~T163~~ | ~~1.3.5~~ | ~~1.3.6~~ | ~~Make a goal over several days (e.g. Woodcutting +300k XP, due in 5 days), train past today's amount, then open **Completed today**~~ | ~~The closed card shows the whole goal's bar, e.g. 190k / 300k XP (63%). Thin dark lines mark where each earlier day ended, today's part is brighter, and a thicker white mark shows where you are now (S21)~~ |
| ~~T162~~ | ~~1.3.5~~ | ~~1.3.5~~ | ~~**ToG** tab when you have skills to catch up before the next visit~~ | ~~Each skill is its own small card: icon, name and XP needed, with **Create task?** on the right. The outline is your ToG color once a task exists for it (S29)~~ |
| ~~T161~~ | ~~1.3.5~~ | ~~1.3.5~~ | ~~**+ Add goal** > Tracks **Minigame / reward points** > Slayer, **Points to gain** `100`, with a due date~~ | ~~If you have 250 points, the card shows 250 / 350 pts and isn't done; it completes when you reach 350 (S30). Points goals made before 1.3.5 keep their total target ("Points goal (total)" when edited)~~ |
| ~~T160~~ | ~~1.3.5~~ | ~~1.3.5~~ | ~~Open a few cards, then **+ Add goal** > **Cancel**; open some again, right-click > **Edit...** > **Cancel**~~ | ~~The opened cards are closed each time (B13)~~ |
| ~~T159~~ | ~~1.3.5~~ | ~~1.3.5~~ | ~~Add an achievement diary tier with **Add missing requirements** ticked, where a requirement is a quest~~ | ~~The quest requirement goals are green like the diary, not blue (B12). A quest you add yourself stays blue~~ |
| ~~T158~~ | ~~1.3.5~~ | ~~1.3.5~~ | ~~**+ Add goal** > **Change...** (icon) > **Skills** tab~~ | ~~All 24 skills fit without a scroll bar (B11)~~ |
| ~~T156~~ | ~~1.3.4~~ | ~~1.3.5~~ | ~~**+ Add goal** > **Change...** (icon), move the mouse over icons on each tab (Skills, Bosses, Items, Icons)~~ | ~~The icon under the mouse gets a lighter background and border (S26)~~ |
| ~~T154~~ | ~~1.3.3~~ | ~~1.3.5~~ | ~~Open a few cards, then switch tabs; open some again and add or edit a goal; open some again and drag a card (or Move to top)~~ | ~~Each time, every opened card closes. Closing and reopening the side panel keeps them open (S1)~~ |


## 1.3.4 (16 tests, 0 open)

Small updates S26 and S27. Do the dev branch steps in GUIDE.md and replace the whole **src** folder as usual. If you haven't tested 1.3.3 yet, its tests are still open below; test them on 1.3.4.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T157~~ | ~~1.3.4~~ | ~~1.3.4~~ | ~~**ToG** tab, after gaining 100k total XP or 1 quest point since your last visit~~ | ~~The "Condition met" line is green; before that, the "Not yet" line is red (S27)~~ |
| ~~T156~~ | ~~1.3.4~~ | ~~1.3.5~~ | ~~**+ Add goal** > **Change...** (icon), move the mouse over icons on each tab (Skills, Bosses, Items, Icons)~~ | ~~The icon under the mouse gets a lighter background and border (S26)~~ |
| ~~T155~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~Open the Tears of Guthix quest journal (quest list > Tears of Guthix)~~ | ~~The ToG tab's Last visit / Next visit match the days the journal gives. **Either way, write down the journal's exact wording about when you can play again and send it to me**, so the plugin can be matched to it (S8)~~ |
| ~~T153~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~Open a goal that has a due date and some days of progress~~ | ~~The daily amount sits in a small rounded tag at the left end of the dashed line on the chart (S6)~~ |
| ~~T152~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~**+ Add goal** > **Change...** (icon) > **Skills** tab~~ | ~~3 columns in the same order as the in-game skills tab: Attack, Hitpoints, Mining across the top, Sailing bottom right (S4)~~ |
| ~~T151~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~In the add form, change **Tracks** a few times~~ | ~~The RuneLite window keeps its size~~ |
| ~~T150~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~**+ Add goal**, Tracks **Boss KC** (then Skill XP and Points)~~ | ~~A label above every box, e.g. **Kills to get** and **Current KC**~~ |
| ~~T149~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~Add a quest or diary tier you haven't done, with **Add missing requirements** ticked~~ | ~~Its skill, combat level and quest point requirement goals have a blue (quest) or green (diary) outline and bar, not tan. Goals made by 1.3.1 or 1.3.2 stay tan~~ |
| ~~T148~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~Drag a card above the top card on Home~~ | ~~A small gap between the blue line and the top card's border (the line no longer sits on it)~~ |
| ~~T147~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~**Filter ▾**~~ | ~~New **ToG tasks**, **Quests** and **Diaries** choices~~ |
| ~~T143~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~A Miscellania goal before visiting~~ | ~~The bar says "Visit Miscellania to check" (or the full text if it fits)~~ |
| ~~T142~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~Hover over card descriptions and bars~~ | ~~Hover text only on text cut off with "..." (not on lines that fit)~~ |
| ~~T141~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~**Groups** tab, click the group box~~ | ~~The whole list opens and stays open while you move the mouse; typing narrows it; picking one shows it~~ |
| ~~T139~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~Add a **Combat level** goal above your level (no need to open the card)~~ | ~~Right away, a second gray line on the card: "To get there: +3 Attack or Strength, or +5 Defence or Hitpoints...". Hover shows the whole line; open the card to see it wrapped. *(Not seen in 1.3.2, reworked in 1.3.3.)*~~ |
| ~~T138~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~In game, open the Achievement Diaries list (quest tab) and right-click a region~~ | ~~One **Add a goal to Steady Goals** for each tier you haven't claimed (e.g. Ardougne Easy, Medium, Hard, Elite), Easy at the top. Each one opens the form with that tier picked. *(Failed in 1.3.2, reworked in 1.3.3.)*~~ |
| ~~T15~~ | ~~1.1~~ | ~~1.3.4~~ | ~~A goal running over several days~~ | ~~The daily amount changes as you fall behind "(+x)" or get ahead "(-x)", and the history chart fills in~~ |


## 1.3.3 (10 tests, 0 open)

Fixes from your 1.3.2 test (B5 gap, B8, B9, B10 diary right-click, S25 requirement colors, S20 combat hint) plus S1, S4, S6 and S8. Several files changed, so do the dev branch steps in GUIDE.md and delete the old **src** folder first. Test in your "Steady Goals test" RuneLite profile.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T155~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~Open the Tears of Guthix quest journal (quest list > Tears of Guthix)~~ | ~~The ToG tab's Last visit / Next visit match the days the journal gives. **Either way, write down the journal's exact wording about when you can play again and send it to me**, so the plugin can be matched to it (S8)~~ |
| ~~T154~~ | ~~1.3.3~~ | ~~1.3.5~~ | ~~Open a few cards, then switch tabs; open some again and add or edit a goal; open some again and drag a card (or Move to top)~~ | ~~Each time, every opened card closes. Closing and reopening the side panel keeps them open (S1)~~ |
| ~~T153~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~Open a goal that has a due date and some days of progress~~ | ~~The daily amount sits in a small rounded tag at the left end of the dashed line on the chart (S6)~~ |
| ~~T152~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~**+ Add goal** > **Change...** (icon) > **Skills** tab~~ | ~~3 columns in the same order as the in-game skills tab: Attack, Hitpoints, Mining across the top, Sailing bottom right (S4)~~ |
| ~~T151~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~In the add form, change **Tracks** a few times~~ | ~~The RuneLite window keeps its size~~ |
| ~~T150~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~**+ Add goal**, Tracks **Boss KC** (then Skill XP and Points)~~ | ~~A label above every box, e.g. **Kills to get** and **Current KC**~~ |
| ~~T149~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~Add a quest or diary tier you haven't done, with **Add missing requirements** ticked~~ | ~~Its skill, combat level and quest point requirement goals have a blue (quest) or green (diary) outline and bar, not tan. Goals made by 1.3.1 or 1.3.2 stay tan~~ |
| ~~T148~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~Drag a card above the top card on Home~~ | ~~A small gap between the blue line and the top card's border (the line no longer sits on it)~~ |
| ~~T139~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~Add a **Combat level** goal above your level (no need to open the card)~~ | ~~Right away, a second gray line on the card: "To get there: +3 Attack or Strength, or +5 Defence or Hitpoints...". Hover shows the whole line; open the card to see it wrapped. *(Not seen in 1.3.2, reworked in 1.3.3.)*~~ |
| ~~T138~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~In game, open the Achievement Diaries list (quest tab) and right-click a region~~ | ~~One **Add a goal to Steady Goals** for each tier you haven't claimed (e.g. Ardougne Easy, Medium, Hard, Elite), Easy at the top. Each one opens the form with that tier picked. *(Failed in 1.3.2, reworked in 1.3.3.)*~~ |


## 1.3.2 (17 tests, 0 open)

Your notes from testing 1.3.1. Several files changed, so do the dev branch steps in GUIDE.md and delete the old **src** folder first. Test in your
"Steady Goals test" RuneLite profile.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T147~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~**Filter ▾**~~ | ~~New **ToG tasks**, **Quests** and **Diaries** choices~~ |
| ~~T146~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~Plugin settings > **Colors**~~ | ~~New Custom goals, Quests, Achievement diaries and Tears of Guthix colors; changing one recolors those cards~~ |
| ~~T145~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~Look at your cards~~ | ~~Outline and bar by type: daily gray, custom goals tan, quests blue, diaries green, ToG light gray with a green box around the bowl. Red shade when behind, green when ahead. Favorites: gold star and gold title, no gold outline~~ |
| ~~T144~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~**ToG** tab after making a task with **Create task?**~~ | ~~That skill's button now says **Edit task?** and opens the task's edit form~~ |
| ~~T143~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~A Miscellania goal before visiting~~ | ~~The bar says "Visit Miscellania to check" (or the full text if it fits)~~ |
| ~~T142~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~Hover over card descriptions and bars~~ | ~~Hover text only on text cut off with "..." (not on lines that fit)~~ |
| ~~T141~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~**Groups** tab, click the group box~~ | ~~The whole list opens and stays open while you move the mouse; typing narrows it; picking one shows it~~ |
| ~~T140~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~Drag a card above the top card on Home~~ | ~~The blue line shows above the top card~~ |
| ~~T139~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~Add a **Combat level** goal above your level (no need to open the card)~~ | ~~Right away, a second gray line on the card: "To get there: +3 Attack or Strength, or +5 Defence or Hitpoints...". Hover shows the whole line; open the card to see it wrapped. *(Not seen in 1.3.2, reworked in 1.3.3.)*~~ |
| ~~T138~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~In game, open the Achievement Diaries list (quest tab) and right-click a region~~ | ~~One **Add a goal to Steady Goals** for each tier you haven't claimed (e.g. Ardougne Easy, Medium, Hard, Elite), Easy at the top. Each one opens the form with that tier picked. *(Failed in 1.3.2, reworked in 1.3.3.)*~~ |
| ~~T137~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~Tracks **Achievement diary**, open the Diary box~~ | ~~Regions A to Z (Ardougne, Desert, Falador...), each Easy, Medium, Hard, Elite. Tiers you've claimed aren't listed~~ |
| ~~T136~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~Right-click Rag and Bone Man III in the Quest list~~ | ~~**Add a goal to Steady Goals** is there now~~ |
| ~~T135~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~Pick **Rag and Bone Man III** with requirements ticked~~ | ~~Its missing requirements are added (Slayer 58 and its quests)~~ |
| ~~T134~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~Tracks **Quest / miniquest**, open the Quest box~~ | ~~Quests you've finished aren't listed. Rag and Bone Man III, The Graveyard and the other new quests are there~~ |
| ~~T133~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~Right-click a card > **Edit...**~~ | ~~The edit form opens in the panel too; **Cancel** goes back to your cards~~ |
| ~~T132~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~In that form, click **Save** with no quest picked~~ | ~~A red message under the form says what's missing; nothing is lost~~ |
| ~~T131~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~**+ Add goal**~~ | ~~The form opens **inside the side panel** (labels above each box), with **Save** and **Cancel** at the bottom. Click the game: the form stays open and the game works normally~~ |


## 1.3.1 (26 tests, 5 open)

Quests, miniquests and achievement diaries, plus B1, B3, S2, S3, S5, S7, S11, S12. New files were added (a `quest` folder and a few more), so do step 2 above and delete the old **src** folder
first. Export your goals before you start (**...** > **Export goals to file...**).

The quest and diary requirements come from the Quest Helper plugin's data (copied into Steady Goals, so nothing is
looked up online). A diary goal counts as done when you **claim the reward** from the diary NPC, which is how the
game marks a finished tier.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| T130 | 1.3.1 | — | Add **Recipe for Disaster** (if not done) | Each subquest you haven't finished is its own goal (e.g. "Recipe for Disaster - Pirate Pete"), shown as "RFD - Pirate Pete" on collapsed cards |
| ~~T129~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~**B3**: a Miscellania goal on an account that hasn't been to Miscellania since the update~~ | ~~"Not done (visit Miscellania to check)"~~ |
| ~~T128~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~**B3**: Miscellania approval goal, check it in Miscellania at 100%, then leave~~ | ~~Done for today. On a later day, away from Miscellania, it says "Not done (approx. N%)" and the number drops each day~~ |
| ~~T127~~ | ~~1.3.1~~ | ~~1.4.3~~ | ~~**B1**: finish a daily task, switch to another account and back~~ | ~~The finished task stays finished (it doesn't flash back to not done)~~ |
| ~~T126~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Look at collapsed cards~~ | ~~The gray description is one line, with short names (Con, lvl, Corp, reqs...). Hover shows the whole text; click the card to see it in full~~ |
| ~~T125~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~**ToG** tab~~ | ~~Skill icons in the skill drop-down and beside each skill to catch up~~ |
| ~~T124~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~A ToG goal's card~~ | ~~The small stone bowl is lighter, easier to see on the dark card~~ |
| ~~T123~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~**Change...** (icon)~~ | ~~A new **Icons** tab (Quests, Achievement diaries, Combat and other game icons). On **Items**, `dragon defender` or `fire cape` (untradeable) can be found~~ |
| ~~T122~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Edit a goal and click its drop-down~~ | ~~The whole list opens with the current choice highlighted and its text selected; typing filters~~ |
| ~~T121~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~**+ Add goal**~~ | ~~Every drop-down (Skill, Boss, Task, Points, Quest...) starts empty~~ |
| ~~T120~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Search `ds2`, `cox`, `rc` or `con`~~ | ~~Finds goals for Dragon Slayer II, Chambers of Xeric, Runecraft and Construction~~ |
| T119 | 1.3.1 | — | Add a quest goal while logged out | It's saved; its requirement goals appear when you log in |
| ~~T118~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Tracks **Combat level**, type a level above yours~~ | ~~Shows your combat level now, and completes when you reach it~~ |
| ~~T117~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Tracks **Quest points**, type 200~~ | ~~Reads your quest points right away and completes at 200~~ |
| T116 | 1.3.1 | — | Claim a diary reward from the diary NPC (if you have one ready) | That tier's goal completes |
| ~~T115~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Tracks **Achievement diary**, pick a tier you haven't done (e.g. Ardougne Medium)~~ | ~~One goal for the tier, plus its missing skills and quests in an "Ardougne Medium diary" group. It doesn't ask for the lower tier~~ |
| ~~T114~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~In game, open the Quest list and right-click a quest~~ | ~~**Add a goal to Steady Goals** opens the form with that quest picked~~ |
| ~~T113~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Add a miniquest (e.g. Enter the Abyss)~~ | ~~Works the same as a quest~~ |
| T112 | 1.3.1 | — | A quest that needs another quest only **started** | The requirement goal is named "Start (quest name)" and completes when you start it |
| T111 | 1.3.1 | — | Start a quest that has a goal, then finish it | The card changes to "Started", then completes by itself (within a minute at most) |
| ~~T110~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~A skill requirement that can be boosted~~ | ~~Its card says "(boostable)"~~ |
| ~~T109~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Add a second quest that shares a requirement with the first (same skill level or same quest)~~ | ~~The shared requirement isn't added twice: the existing goal is used and joins the new group too~~ |
| ~~T108~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~**Groups** tab~~ | ~~A group named after the quest holding all of it, and a group for each sub-quest that has its own missing requirements (e.g. "Monkey Madness I")~~ |
| ~~T107~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Look at the new quest card~~ | ~~It's in **Locked** with "Not started, X of Y requirements done"~~ |
| ~~T106~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Pick a quest you haven't done that needs other quests and skills (e.g. Monkey Madness II), leave **Add missing requirements** ticked, save~~ | ~~The quest goal plus one goal for each requirement you don't have yet (e.g. "Agility level 55", "Monkey Madness I"). Requirements you already have are skipped. Items are never added~~ |
| ~~T105~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~**+ Add goal**, Tracks **Quest / miniquest**, click the Quest box~~ | ~~The whole A to Z list opens. Type `mm2`: Monkey Madness II is left~~ |


## 1.2.5 (11 tests, 0 open)

Fixes the Plugin Hub reviewer asked for. RuneLite now wants plugins to save and open files through its own safe file tool, and to use its named game
values instead of raw numbers. Only three places changed: Export, Import, and three numbers (the stone bowl
picture, the Skills tab, and quest points). Everything else is the same as 1.2.2.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T104~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~ToG tab~~ | ~~The quest point check (QP since your last visit) still shows the right number~~ |
| ~~T103~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~Right-click a skill in the in-game Skills tab~~ | ~~"Add a goal to Steady Goals" is still there~~ |
| ~~T102~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~Look at a ToG goal's card~~ | ~~The small stone bowl is still under the skill icon~~ |
| ~~T101~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~**...** > **Restore a backup...**~~ | ~~Same list of backups as before~~ |
| ~~T100~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~Delete one goal, import the same file again, choose **Add**~~ | ~~"Imported 1 goal." and it's back~~ |
| ~~T99~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~Choose **Add to my goals**~~ | ~~"No new goals: you already had all of them."~~ |
| ~~T98~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~**...** > **Import goals from file...**, pick the file from T2~~ | ~~"The file has N goals" with Add / Replace / Cancel~~ |
| ~~T97~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~Export and type a name without `.json` (e.g. `test`)~~ | ~~The file is saved as `test.json`~~ |
| ~~T96~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~Export again to the same name~~ | ~~It asks "... already exists. Replace it?". **No** stops; **Yes** saves~~ |
| ~~T95~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~Click **Save**~~ | ~~"Saved your goals to steady-goals-(today's date).json." The file is in the folder you picked~~ |
| ~~T94~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~**...** > **Export goals to file...**~~ | ~~A save window named "Export goals", showing only .json files, with the name `steady-goals-<today>.json` filled in~~ |


## 1.2.2 (8 tests, 0 open)

Code clean-up. Nothing should look or work differently: the code was tidied and split into smaller files. New files appeared
(for example `TogView.java` and `CardMenu.java`), so do step 2 above and delete the old **src** folder first.
A quick check of the parts that moved:

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T93~~ | ~~1.2.2~~ | ~~1.2.2~~ | ~~Search box and Filter ▾~~ | ~~Same results as before~~ |
| ~~T92~~ | ~~1.2.2~~ | ~~1.2.2~~ | ~~Finish a daily task with the panel open, and another with it closed~~ | ~~Sparkle, then it moves to Completed today (the closed one sparkles when you open the panel)~~ |
| ~~T91~~ | ~~1.2.2~~ | ~~1.2.2~~ | ~~ToG tab: change the skill, **Set...** a date, **Create task?**~~ | ~~Same as before~~ |
| ~~T90~~ | ~~1.2.2~~ | ~~1.2.2~~ | ~~Groups tab: pick a group, **...** > New / Rename / Delete group~~ | ~~Same as before~~ |
| ~~T89~~ | ~~1.2.2~~ | ~~1.2.2~~ | ~~Right-click cards: Edit, Set current KC, Mark complete / Undo, Archive, Delete, and the overdue options~~ | ~~Same menus and messages as before~~ |
| ~~T88~~ | ~~1.2.2~~ | ~~1.2.2~~ | ~~Click Future / Locked / Completed today headings~~ | ~~They collapse and expand~~ |
| ~~T87~~ | ~~1.2.2~~ | ~~1.2.2~~ | ~~Drag a card, and right-click > **Move to top** / **Move to bottom** (also with a Filter or Search on)~~ | ~~Cards move as before; hidden tasks keep their places~~ |
| ~~T86~~ | ~~1.2.2~~ | ~~1.2.2~~ | ~~Switch between Home, Groups, Archive and ToG~~ | ~~Each tab looks the same as in fix3~~ |


## 1.2.1-fix3 (9 tests, 0 open)

Your notes from testing fix2.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T85~~ | ~~1.2.1-fix3~~ | ~~1.4.2~~ | ~~Switch to another account~~ | ~~Its Last visit isn't set to today by mistake~~ |
| ~~T84~~ | ~~1.2.1-fix3~~ | ~~1.4.2~~ | ~~Walk into Juna's cave and out without playing~~ | ~~Last visit doesn't change~~ |
| ~~T83~~ | ~~1.2.1-fix3~~ | ~~1.4.2~~ | ~~Type a ToG last visit with **Set...**, then play Tears of Guthix~~ | ~~When Juna's XP arrives, Last visit changes to today~~ |
| ~~T82~~ | ~~1.2.1-fix3~~ | ~~1.2.1-fix3~~ | ~~Expand a goal with a due date~~ | ~~The dashed line on the chart has its amount (e.g. "23.4k XP") on the left~~ |
| ~~T81~~ | ~~1.2.1-fix3~~ | ~~1.2.1-fix3~~ | ~~ToG > **Create task?**~~ | ~~The name has no "(ToG)"; a small stone bowl sits under the skill icon (hover: "Tears of Guthix goal"). Goals made before fix3 keep their old names~~ |
| ~~T80~~ | ~~1.2.1-fix3~~ | ~~1.2.1-fix3~~ | ~~First goal form after starting RuneLite, Tracks = Boss KC with no boss picked~~ | ~~The plain plugin icon, not Abyssal Sire~~ |
| ~~T79~~ | ~~1.2.1-fix3~~ | ~~1.2.1-fix3~~ | ~~**+ Add goal**, leave Number of days empty and click the **Due date** button~~ | ~~The calendar opens; picking a date fills in the days~~ |
| ~~T78~~ | ~~1.2.1-fix3~~ | ~~1.2.1-fix3~~ | ~~**+ Add goal** > **Change...** (icon) > **Bosses** tab, type `vork`~~ | ~~Only Vorkath is left~~ |
| ~~T77~~ | ~~1.2.1-fix3~~ | ~~1.2.1-fix3~~ | ~~**+ Add goal**, click the **Boss** box (not just its arrow)~~ | ~~The list opens. Same for the Skill, Task and Points boxes~~ |


## 1.2.1-fix2 (31 tests, 0 open)

Your notes from testing 1.2.1. Also lists the 1.2.1 tests you confirmed while testing fix2.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T76~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~A favorite that's behind, ahead or overdue~~ | ~~Gold outline, but the card keeps its red or green shade~~ |
| ~~T75~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~Hover over a long title cut short with "..."~~ | ~~Shows the whole name~~ |
| ~~T74~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~Search `zulrah` (or a skill or points name)~~ | ~~Also finds goals that track it, whatever their name~~ |
| ~~T73~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~ToG skill drop-down~~ | ~~A to Z~~ |
| ~~T72~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~ToG > **Create task?**~~ | ~~Due the day **before** Tears of Guthix is ready~~ |
| ~~T71~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~Type days or pick a date, then click **✕** next to the date~~ | ~~Back to no due date~~ |
| ~~T70~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~Tick that box and add another undated goal~~ | ~~No message~~ |
| ~~T69~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~Save a goal without days or a date~~ | ~~A message: it has no due date and goes in **Future**, with a **Do not show this message again** box~~ |
| ~~T68~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~**+ Add goal**~~ | ~~No tick box: Number of days is empty and Due date says **No due date**. "Repeat" now says **One-time goal**~~ |
| ~~T67~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Finish a task with the panel closed, then open it~~ | ~~It's still where it was, sparkles, then moves~~ |
| ~~T66~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Finish a task with the panel open~~ | ~~A short gold sparkle on the card, then it moves to Completed today~~ |
| ~~T64~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~ToG tab before going~~ | ~~A red line if you haven't gained 100k total XP or 1 quest point since your last visit~~ |
| ~~T63~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**ToG** tab, pick the skill you want Tears of Guthix to train~~ | ~~Skills with less XP are listed with the XP each needs (+1). **Create task?** makes a goal due at your next visit~~ |
| ~~T62~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~In game, open the **Skills** tab and right-click a skill~~ | ~~**Add a goal to Steady Goals** opens the add form with that skill picked~~ |
| ~~T61~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Turn on chat reminders (plugin settings > Notifications: **Due tomorrow in Chat Box**, **Overdue in Chat Box**)~~ | ~~A chat message the day before a goal is due, and when it becomes overdue (once each)~~ |
| ~~T60~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**+ Add goal** > Tracks **Completion (when its requirements are done)**, tick 2 goals under Requires~~ | ~~A card "0 / 2 requirements done" that completes itself when both are done~~ |
| ~~T59~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Make goal A require B, then try to make B require A~~ | ~~Refused: "That would make a loop"~~ |
| ~~T58~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Edit a goal > **Requires** > tick another goal~~ | ~~It moves to **Locked**, grayed, "Locked: needs …", and makes no progress. Once the other goal is done it unlocks; a "+X" goal counts from that moment~~ |
| ~~T57~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**Groups** tab > **...** > **Delete group...**~~ | ~~A warning saying how many goals are only in that group (those are deleted); goals also in another group stay~~ |
| ~~T56~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Put one goal in two groups~~ | ~~One card on Home, shown in both groups' tabs and counts~~ |
| ~~T55~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**+ Add goal** > **Groups** > **New group...** "Barrows prep"~~ | ~~The card shows "· Barrows prep"; the **Groups** tab shows it with "0 / 1 done"~~ |
| ~~T54~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Right-click a card > **Move to top** / **Move to bottom**~~ | ~~Moves within its section~~ |
| ~~T53~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**Long-term** filter~~ | ~~Goals due in more than 3 days, or with no date (change the 3 in the plugin settings)~~ |
| ~~T52~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Type in **Search**~~ | ~~Only cards whose name matches~~ |
| ~~T51~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**Filter ▾**~~ | ~~All, Favorites, Long-term, Skills, Bosses, Points, Game dailies, Manual, Daily tasks, or one Group. Remembered after closing RuneLite~~ |
| ~~T50~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Card done for today~~ | ~~About half gray (not fully gray). Done and ahead, or finished before its due date: slight green shade~~ |
| ~~T49~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Right-click any goal > **Mark complete**~~ | ~~It's done (and counts as done for anything that requires it). **Undo complete** reopens it~~ |
| ~~T44~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Edit a dated goal and click **✕** next to the date~~ | ~~It moves back to Future with what's left as the goal~~ |
| ~~T43~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Gain some XP, then right-click it > **Edit...**, Days left `4`~~ | ~~What's left becomes the goal: e.g. 150k left over 4 days = 37.5k a day~~ |
| ~~T42~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Save it without days or a date~~ | ~~It goes in the **Future** section near the bottom of Home, with an "overall" bar (e.g. 0 / 200k XP overall)~~ |
| ~~T41~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**+ Add goal**, Skill XP~~ | ~~No days or due date filled in, and **Day resets at** says **Local midnight**~~ |


## 1.2.1 (27 tests, 0 open)

The 1.2 list you accepted. Before you start: export your goals (**...** > **Export goals to file...**). 1.2.1 reads 1.1.6 goals as they are,
but it's a big update. The old **view box** and **Sort** button are gone; your goals keep the order they had.

**1.2.1-fix1:** dragging a card by its title, icon or gray text now moves it (before, only the blue line moved).

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T67~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Finish a task with the panel closed, then open it~~ | ~~It's still where it was, sparkles, then moves~~ |
| ~~T66~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Finish a task with the panel open~~ | ~~A short gold sparkle on the card, then it moves to Completed today~~ |
| ~~T65~~ | ~~1.2.1~~ | ~~1.4.2~~ | ~~Visit the Tears of Guthix cave~~ | ~~Last visit updates by itself when you leave. **Set...** lets you type a visit the plugin missed~~ |
| ~~T64~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~ToG tab before going~~ | ~~A red line if you haven't gained 100k total XP or 1 quest point since your last visit~~ |
| ~~T63~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**ToG** tab, pick the skill you want Tears of Guthix to train~~ | ~~Skills with less XP are listed with the XP each needs (+1). **Create task?** makes a goal due at your next visit~~ |
| ~~T62~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~In game, open the **Skills** tab and right-click a skill~~ | ~~**Add a goal to Steady Goals** opens the add form with that skill picked~~ |
| ~~T61~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Turn on chat reminders (plugin settings > Notifications: **Due tomorrow in Chat Box**, **Overdue in Chat Box**)~~ | ~~A chat message the day before a goal is due, and when it becomes overdue (once each)~~ |
| ~~T60~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**+ Add goal** > Tracks **Completion (when its requirements are done)**, tick 2 goals under Requires~~ | ~~A card "0 / 2 requirements done" that completes itself when both are done~~ |
| ~~T59~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Make goal A require B, then try to make B require A~~ | ~~Refused: "That would make a loop"~~ |
| ~~T58~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Edit a goal > **Requires** > tick another goal~~ | ~~It moves to **Locked**, grayed, "Locked: needs …", and makes no progress. Once the other goal is done it unlocks; a "+X" goal counts from that moment~~ |
| ~~T57~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**Groups** tab > **...** > **Delete group...**~~ | ~~A warning saying how many goals are only in that group (those are deleted); goals also in another group stay~~ |
| ~~T56~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Put one goal in two groups~~ | ~~One card on Home, shown in both groups' tabs and counts~~ |
| ~~T55~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**+ Add goal** > **Groups** > **New group...** "Barrows prep"~~ | ~~The card shows "· Barrows prep"; the **Groups** tab shows it with "0 / 1 done"~~ |
| ~~T54~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Right-click a card > **Move to top** / **Move to bottom**~~ | ~~Moves within its section~~ |
| ~~T53~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**Long-term** filter~~ | ~~Goals due in more than 3 days, or with no date (change the 3 in the plugin settings)~~ |
| ~~T52~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Type in **Search**~~ | ~~Only cards whose name matches~~ |
| ~~T51~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**Filter ▾**~~ | ~~All, Favorites, Long-term, Skills, Bosses, Points, Game dailies, Manual, Daily tasks, or one Group. Remembered after closing RuneLite~~ |
| ~~T50~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Card done for today~~ | ~~About half gray (not fully gray). Done and ahead, or finished before its due date: slight green shade~~ |
| ~~T49~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Right-click any goal > **Mark complete**~~ | ~~It's done (and counts as done for anything that requires it). **Undo complete** reopens it~~ |
| ~~T48~~ | ~~1.2.1~~ | ~~1.4.1~~ | ~~**Mark as missed...**~~ | ~~Asks first, then moves it to **Archive > Missed** (right-click > **Restore (try again)** brings it back)~~ |
| ~~T47~~ | ~~1.2.1~~ | ~~1.3.6~~ | ~~**Rebuild...**, 3 days~~ | ~~What's left spread over 3 days (300k left = 100k a day)~~ |
| ~~T46~~ | ~~1.2.1~~ | ~~1.3.6~~ | ~~**Suggested extension** on a goal with no progress in the last 7 days~~ | ~~Grayed out; hover says "Average daily rate unknown"~~ |
| ~~T45~~ | ~~1.2.1~~ | ~~1.3.6~~ | ~~A goal past its due date (or set one to 1 day and wait a day)~~ | ~~Slight red shade, "overdue". Right-click: **Due tomorrow**, **Suggested extension**, **Rebuild...**, **Mark as missed...**~~ |
| ~~T44~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Edit a dated goal and click **✕** next to the date~~ | ~~It moves back to Future with what's left as the goal~~ |
| ~~T43~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Gain some XP, then right-click it > **Edit...**, Days left `4`~~ | ~~What's left becomes the goal: e.g. 150k left over 4 days = 37.5k a day~~ |
| ~~T42~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Save it without days or a date~~ | ~~It goes in the **Future** section near the bottom of Home, with an "overall" bar (e.g. 0 / 200k XP overall)~~ |
| ~~T41~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**+ Add goal**, Skill XP~~ | ~~No days or due date filled in, and **Day resets at** says **Local midnight**~~ |


## 1.1.6 (8 tests, 0 open)

Your requests from testing 1.1.5.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T40~~ | ~~1.1.6~~ | ~~1.1.6~~ | ~~Look anywhere in the panel~~ | ~~"Favorite" is spelt the American way. Your stars and favorite color setting are kept~~ |
| ~~T39~~ | ~~1.1.6~~ | ~~1.1.6~~ | ~~A deadline goal where you did more than today's amount~~ | ~~In "Completed today" it has a faint green tint; one that's just done is plain gray~~ |
| ~~T38~~ | ~~1.1.6~~ | ~~1.1.6~~ | ~~Right-click a daily task > **Archive (stop repeating)...**~~ | ~~Asks first, then moves it and its history to the **Archive** tab~~ |
| ~~T37~~ | ~~1.1.6~~ | ~~1.1.6~~ | ~~The next day~~ | ~~The daily is back in your list as not done; the history chart shows the day you marked as done~~ |
| ~~T36~~ | ~~1.1.6~~ | ~~1.1.6~~ | ~~Right-click a daily task that isn't done > **Mark complete for today**~~ | ~~It moves to "Completed today". Right-click again > **Undo complete for today** puts it back~~ |
| ~~T35~~ | ~~1.1.6~~ | ~~1.1.6~~ | ~~A KC goal you made in 1.1.5 or earlier~~ | ~~Unchanged: it keeps its total target, and the edit box says "KC goal (total)"~~ |
| ~~T34~~ | ~~1.1.6~~ | ~~1.1.6~~ | ~~A Boss KC goal for a boss RuneLite doesn't know yet~~ | ~~It waits, and counts from your KC the first time it sees it (kill message, `!kc`, or Boss Kill Log)~~ |
| ~~T33~~ | ~~1.1.6~~ | ~~1.1.6~~ | ~~**+ Add goal**, pick **Boss KC** > Zulrah, set a due date~~ | ~~The box is called **Kills to get**. Type `50`: the goal is 50 more kills by that date. If RuneLite knows you're on 300 KC, the card shows 300 / 350 KC~~ |


## 1.1.5 (1 test, 0 open)

**1.1.5** = the 1.1.4 clean-up plus a fix: Boss KC from RuneLite (`!kc`, Boss Kill Log, kill messages) now also
matches bosses whose names differ slightly, such as **Barrows** (RuneLite calls it "Barrows Chests"),
**The Leviathan** and **The Whisperer**. Waiting KC goals also pick up a remembered KC when you log in.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T32~~ | ~~1.1.5~~ | ~~1.4.3~~ | ~~Boss KC goals for bosses with different names (Barrows, The Leviathan, The Whisperer) and other bosses~~ | ~~The KC is picked up from kill messages, `!kc` and the Boss Kill Log~~ |


## 1.1.3 (7 tests, 0 open)

Look and icons.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T31~~ | ~~1.1.3~~ | ~~1.1.3~~ | ~~Hover over a card~~ | ~~It lightens slightly~~ |
| ~~T30~~ | ~~1.1.3~~ | ~~1.1.3~~ | ~~A task that's done for today~~ | ~~Its icon is faded gray~~ |
| ~~T29~~ | ~~1.1.3~~ | ~~1.1.3~~ | ~~A game daily (e.g. Zaff's battlestaves)~~ | ~~Shows the item (battlestaff) as its icon~~ |
| ~~T28~~ | ~~1.1.3~~ | ~~1.1.3~~ | ~~Edit the goal again, **Change...** > **Use default**~~ | ~~The card goes back to the default icon~~ |
| ~~T27~~ | ~~1.1.3~~ | ~~1.1.3~~ | ~~Click **Change...** next to Icon~~ | ~~A window with **Skills**, **Bosses** and **Items** tabs. On Items, type `rune` and pick any item; the card uses it after you save~~ |
| ~~T26~~ | ~~1.1.3~~ | ~~1.1.3~~ | ~~**+ Add goal**, pick Skill XP > Woodcutting~~ | ~~The **Icon** row shows the Woodcutting icon. Switching to Boss KC > Vorkath shows the Vorkath hiscore icon~~ |
| ~~T25~~ | ~~1.1.3~~ | ~~1.1.3~~ | ~~Open the panel with your existing goals~~ | ~~Each card has an icon on the left, a bold title and a gray line such as "Mining XP, due Sat Dec 12". Rounded, softly shaded cards; behind / ahead / favorite cards have a faint red / green / gold tint~~ |


## 1.1.2 (5 tests, 0 open)

Data safety checks.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T24~~ | ~~1.1.2~~ | ~~1.1.2~~ | ~~Pick "Before last import/restore" and click OK~~ | ~~Your goals go back to how they were before the import~~ |
| ~~T23~~ | ~~1.1.2~~ | ~~1.1.2~~ | ~~**...** > **Restore a backup...**~~ | ~~A list such as "Before plugin update" and "Before last import/restore", with dates and goal counts~~ |
| ~~T22~~ | ~~1.1.2~~ | ~~1.1.2~~ | ~~Delete a test goal, then **...** > **Import goals from file...**, pick that file, choose **Add to my goals**~~ | ~~Only the deleted goal comes back ("Imported 1 goal.")~~ |
| ~~T21~~ | ~~1.1.2~~ | ~~1.1.2~~ | ~~**...** > **Export goals to file...**, save it~~ | ~~A `steady-goals-<date>.json` file; message "Saved your goals to ..."~~ |
| ~~T20~~ | ~~1.1.2~~ | ~~1.1.2~~ | ~~Start 1.1.2 with goals you made in 1.1.1~~ | ~~All your goals are still there, no warning~~ |


## 1.1.1 (2 tests, 0 open)

Boss KC from RuneLite (needs RuneLite's Chat Commands plugin on).

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T19~~ | ~~1.1.1~~ | ~~1.4.1~~ | ~~Kill a boss on mobile, then log in with the plugin~~ | ~~The KC updates on your next kill, or when you open the Boss Kill Log or type `!kc` (the game doesn't send KC at login)~~ |
| ~~T18~~ | ~~1.1.1~~ | ~~1.4.3~~ | ~~Add **Boss KC** goal, then open the in-game Adventure Log > Boss Kill Log (or type `!kc Barrows`)~~ | ~~KC fills in automatically if RuneLite knows it (needs RuneLite's Chat Commands plugin on)~~ |


## 1.1 (17 tests, 1 open)

The basics.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| T17 | 1.1 | — | Earn Slayer, NMZ or Tithe Farm points on mobile, then log in with the plugin | Points goals catch up straight away |
| ~~T16~~ | ~~1.1~~ | ~~1.3.6~~ | ~~Gain XP on mobile or another computer, then log in with the plugin~~ | ~~Skill goals catch up straight away and count it for that day~~ |
| ~~T15~~ | ~~1.1~~ | ~~1.3.4~~ | ~~A goal running over several days~~ | ~~The daily amount changes as you fall behind "(+x)" or get ahead "(-x)", and the history chart fills in~~ |
| ~~T14~~ | ~~1.1~~ | ~~1.1~~ | ~~Turn the plugin off and on (Configuration panel)~~ | ~~Sidebar button disappears and comes back; goals kept~~ |
| ~~T13~~ | ~~1.1~~ | ~~1.1~~ | ~~Log out and back in, or switch account~~ | ~~Each account keeps its own goals~~ |
| ~~T12~~ | ~~1.1~~ | ~~1.1~~ | ~~Add **Game daily task**: Zaff's battlestaves~~ | ~~Shows done/not done for today~~ |
| ~~T11~~ | ~~1.1~~ | ~~1.1~~ | ~~Add **Minigame / reward points** (Slayer, NMZ, Tithe Farm)~~ | ~~Reads your balance straight away~~ |
| ~~T10~~ | ~~1.1~~ | ~~1.1~~ | ~~Right-click a daily task > **Archive (stop repeating)...**~~ | ~~After you confirm, it moves to the **Archive** tab with its history; right-click there to Restore~~ |
| ~~T9~~ | ~~1.1~~ | ~~1.1~~ | ~~Right-click a boss goal > **Set current KC**~~ | ~~Box is already filled with the KC RuneLite knows~~ |
| ~~T8~~ | ~~1.1~~ | ~~1.1~~ | ~~Click a section heading (Future, Locked, Completed today)~~ | ~~The section collapses / expands. "Completed today" starts collapsed~~ |
| ~~T7~~ | ~~1.1~~ | ~~1.1~~ | ~~Drag a card up or down~~ | ~~A line shows where it will land; it stays there tomorrow too~~ |
| ~~T6~~ | ~~1.1~~ | ~~1.1~~ | ~~Click the ☆ star~~ | ~~Gold outline; the card stays where it is (use **Filter ▾ > Favorites** to see only favorites)~~ |
| ~~T5~~ | ~~1.1~~ | ~~1.1~~ | ~~Click a card's icon, title or gray description~~ | ~~"… due today" on the top bar, goal-only progress bar (e.g. 12k / 50k), "x d left" and the chart~~ |
| ~~T4~~ | ~~1.1~~ | ~~1.1~~ | ~~Add one without Start tomorrow, chop logs~~ | ~~Blue card's bar fills on every XP drop~~ |
| ~~T3~~ | ~~1.1~~ | ~~1.1~~ | ~~Tick **Start tomorrow?** and save~~ | ~~Card says "Starts tomorrow"; XP gained today doesn't count~~ |
| ~~T2~~ | ~~1.1~~ | ~~1.1~~ | ~~XP to gain `50k`, Number of days `3`~~ | ~~Due date updates to match; changing the date (calendar button) updates the days~~ |
| ~~T1~~ | ~~1.1~~ | ~~1.1~~ | ~~**+ Add goal**: Skill XP, type `wood` in the Skill box~~ | ~~The list filters to Woodcutting~~ |


You should normally never see a red warning box at the top of the panel. If you do, don't click anything else:
click **...** > **Export goals to file...**, then send me the file and a screenshot.

**Run the automatic tests** (optional): Gradle panel > **Tasks > verification > test**.

---
