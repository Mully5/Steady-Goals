# Steady Goals: step-by-step guide

No coding or GitHub experience needed. Do the parts in order. Parts 1 to 3 are done once.

---

## Part 1. Install the tools (once)

1. **GitHub account.** Go to https://github.com and sign up (free).
2. **GitHub Desktop.** Download from https://desktop.github.com, install it, and sign in with your GitHub account.
   This lets you upload code with buttons instead of typing commands.
3. **IntelliJ IDEA Community Edition** (free). Download from https://www.jetbrains.com/idea/download
   and pick **Community Edition** (scroll down past Ultimate). Install with the default options.
   This is the program that builds the plugin and starts a test copy of RuneLite.

You don't need to install Java separately; IntelliJ downloads it for you in Part 3.

---

## Part 2. Put the plugin on GitHub (once)

**Create the repository (the plugin's home on GitHub)**

1. On https://github.com, click the **+** at the top right, then **New repository**.
2. Repository name: `steady-goals`.
3. Choose **Public**. (The Plugin Hub can only use public repositories.)
4. Leave "Add a README file" **unticked**. Leave ".gitignore" as **None**.
5. Under **Choose a license**, pick **BSD 2-Clause "Simplified" License**.
6. Click **Create repository**.

**Download it to your PC**

7. Open **GitHub Desktop**. Click **File > Clone repository**.
8. Pick `steady-goals` from the list. Set the **Local path** to a folder that is **not inside OneDrive**, for example
   `C:\Users\you\GitHub\steady-goals` (OneDrive locks build files and makes runs fail), and click **Clone**.

**Add the plugin files**

9. Right-click `steady-goals-v1.1.zip` and choose **Extract All**.
10. Open the extracted folder, then the `steady-goals` folder inside it.
11. Select everything in it (**Ctrl+A**), copy (**Ctrl+C**), open the folder from step 8, and paste (**Ctrl+V**).
    If Windows asks about `LICENSE`, choose **Replace**.
12. In that folder, right-click `runelite-plugin.properties` > **Open with > Notepad** and change two lines:
    - `author=` the name you want shown on the Plugin Hub.
    - `support=https://github.com/Mully5/Steady-Goals` (already filled in with your GitHub username).
    Save and close.

**Upload (commit and push)**

13. Back in GitHub Desktop, the left side now lists all the new files.
14. At the bottom left, type a **Summary** such as `First version` (required: the Commit button stays greyed out until
    you do), then click **Commit to main**.
15. Click **Push origin** at the top. Refresh your repository page on github.com: the files are there.

Every later change works the same way: change files in that folder, then type a **Summary** (required), **Commit** and **Push** in GitHub Desktop.

**Updating to a new version I send you**

1. Optional but a good habit: in the plugin, click **...** (next to + Add goal) > **Export goals to file...** and save the file
   somewhere safe. Then close the test copy of RuneLite.
2. In your `steady-goals` folder, delete the **src** folder (new versions can remove or rename files, and this clears the old ones).
3. Extract the new zip. Open its inner `steady-goals` folder, select **everything inside it** (Ctrl+A), copy, and paste
   into your own project folder, choosing **Replace** for every file. Copy the *contents*, not the folder itself:
   you should **not** end up with a second `steady-goals` folder inside yours (delete it if you do).
   **Check:** open `build.gradle` in your project folder; the `version =` line must show the new version number.
4. `runelite-plugin.properties` now comes with your `support=` link and `build=standard` filled in, so there's nothing to put back.
5. In GitHub Desktop, type a **Summary** at the bottom left (required), e.g. `Update to 1.2.5`, click **Commit to main**,
   then **Push origin**.
6. In IntelliJ, open the **Gradle** panel (elephant icon on the right edge) and click the **Reload All Gradle Projects**
   button at the top of that panel (two circling arrows). Then run **Tasks > other > run** as usual.
   (The `.gradle` and `build` folders showing in orange is normal: Git ignores them.)

**If running fails with "Unable to delete directory ... build\classes"**

Something still has the old build files open. Usually it's a test copy of RuneLite that's still running, or OneDrive
syncing the project folder.
1. Close every test RuneLite window. In IntelliJ's **Run** panel, click the red square (Stop) if it's lit.
2. If your `steady-goals` folder is inside **OneDrive**, pause OneDrive while you build: click the OneDrive cloud icon
   by the clock > the gear (Settings) > **Pause syncing** > 2 hours.
3. In the Gradle panel, run **Tasks > build > clean**, then **Tasks > other > run** again.
4. Still stuck? Close IntelliJ, delete the `build` folder inside `steady-goals` in File Explorer, reopen IntelliJ and run.

**If running fails with "non-zero exit value -1073741819" (or 0xC0000005)**

The test RuneLite crashed on start, usually because IntelliJ is running it with the wrong Java version (for example
after opening the project from a new folder). Steady Goals is built and tested with Java 11.
1. **File > Settings > Build, Execution, Deployment > Build Tools > Gradle.**
   - **Distribution:** Wrapper.
   - **Gradle JVM:** pick **11** (Eclipse Temurin). If it isn't listed, choose **Download JDK...**, version **11**,
     vendor **Eclipse Temurin**.
   - Click **OK**.
2. **File > Project Structure > Project > SDK:** pick the same **11**, then **OK**.
3. In the Gradle panel, click **Reload All Gradle Projects**, then run **Tasks > other > run** again.
4. Still crashing? Look in your project folder for a file named `hs_err_pid....log` and send it to me.

**If syncing says "incompatible Java 11 and Gradle 9.x"**

IntelliJ upgraded the project's Gradle. Open `gradle/wrapper/gradle-wrapper.properties` and make sure the
`distributionUrl` line ends in `gradle-8.10-all.zip` (copy the whole file from the latest zip if unsure), save,
then **Reload All Gradle Projects**. If IntelliJ offers to upgrade Gradle, click **Dismiss**.

**Moving the project out of OneDrive (once)**
1. Close IntelliJ and every test RuneLite window.
2. Open **Task Manager** (Ctrl+Shift+Esc). On **Processes**, end anything named **Java**, **OpenJDK Platform binary**
   or **OpenJDK** (right-click > **End task**). These are leftover Gradle helpers that keep files locked.
3. In File Explorer, open your project folder and delete the `build` and `.gradle` folders inside it (they're rebuilt
   automatically). If Windows says a file is in use, repeat step 2.
4. Make a new folder `C:\Users\<your name>\GitHub`. **Cut** (Ctrl+X) the whole project folder from OneDrive and
   **paste** (Ctrl+V) it there.
5. Open **GitHub Desktop**. It will say the repository can't be found: click **Locate...** and pick the folder in its
   new place. Your history and commits are kept.
6. Open IntelliJ: **File > Open**, choose the folder in its new place, click **Trust Project**, wait for the sync, then
   run **Tasks > other > run** from the Gradle panel. (You can remove the old entry from IntelliJ's recent projects.)

**Working on a new version without touching the live one (dev branch)**

The Plugin Hub only builds the exact commit RuneLite merged, so nothing you push changes the live plugin. To keep
things tidy, the `main` branch always holds the live version and new versions go on a `dev` branch. A branch is not a
separate folder: your one project folder shows whichever branch is picked in GitHub Desktop.

1. In GitHub Desktop, **Current branch** > **dev** (create it once with **New branch** if it isn't there).
2. Delete the **src** folder, then copy everything from the new zip into the project folder (replace when asked).
3. Type a summary (e.g. `1.3.2`), click **Commit to dev**, then **Push origin**.
4. Test in IntelliJ as usual. If a Gradle reload button appears, click it.
5. To see the live version again, pick **main**: the folder switches back by itself. Always commit before switching;
   if GitHub Desktop asks about changes, choose **Leave my changes on dev**.
6. When a version is ready to release: on **main**, choose **Branch** > **Merge into current branch...** > **dev**,
   click **Push origin**, then follow Part 4 with the new commit.

---

## Part 3. Run it on your PC to test

**Open the project (first time only)**

1. Open IntelliJ IDEA. Click **Open** and choose the `steady-goals` folder from Part 2, step 8.
2. If asked "Trust project?", click **Trust Project**.
3. Wait while it says "Gradle sync" / "Importing" at the bottom. The first time takes a few minutes
   because it downloads RuneLite.
4. If a yellow bar says **Project JDK is not defined** (or the sync fails mentioning Java):
   **File > Project Structure > Project > SDK > Download JDK**, choose version **11**, vendor **Eclipse Temurin**,
   click **Download**, then **OK**. IntelliJ will sync again.

**Start RuneLite with the plugin**

5. On the right edge of IntelliJ, click the **Gradle** button (elephant icon).
6. Open **steady-goals > Tasks > other** and double-click **run**.
7. A developer copy of RuneLite opens with Steady Goals already loaded. It runs separately from your
   normal RuneLite.
8. **Logging in with a Jagex account:** ignore the game's own "New User / Existing User" buttons; those try to send
   you to the Jagex Launcher. Instead use RuneLite's **sidebar** on the right edge of the window (if you only see a
   thin strip, click the small arrow at the top right to open it). Among its icons is a **Jagex account** button
   (next to the developer tools icon, which only appears in this test copy). Click it, choose **Add Jagex Account**,
   sign in in the window that pops up, pick your character, then click **Play Now** on the login screen.
   Next time you only pick the character and click Play Now.
9. Open the plugin from the sidebar (the calendar icon) and try the checks below.

**If something goes wrong:** the **Run** window at the bottom of IntelliJ shows what happened. Copy the red
text (click in it, **Ctrl+A**, **Ctrl+C**) and paste it to me.

**Things to check**

| Try this | You should see |
|---|---|
| **+ Add goal**: Skill XP, type `wood` in the Skill box | The list filters to Woodcutting |
| XP to gain `50k`, Number of days `3` | Due date updates to match; changing the date (calendar button) updates the days |
| Tick **Start tomorrow?** and save | Card says "Starts tomorrow"; XP gained today doesn't count |
| Add one without Start tomorrow, chop logs | Blue card's bar fills on every XP drop |
| Click a card's icon, title or grey description | "… due today" on the top bar, goal-only progress bar (e.g. 12k / 50k), "x d left" and the chart |
| Click the ☆ star | Gold outline; the card stays where it is (use **Filter ▾ > Favorites** to see only favorites) |
| Drag a card up or down | A line shows where it will land; it stays there tomorrow too |
| Click a section heading (Future, Locked, Completed today) | The section collapses / expands. "Completed today" starts collapsed |
| Add **Boss KC** goal, then open the in-game Adventure Log > Boss Kill Log (or type `!kc Barrows`) | KC fills in automatically if RuneLite knows it |
| Right-click a boss goal > **Set current KC** | Box is already filled with the KC RuneLite knows |
| Right-click a daily task > **Archive (stop repeating)...** | After you confirm, it moves to the **Archive** tab with its history; right-click there to Restore |
| Add **Minigame / reward points** (Slayer, NMZ, Tithe Farm) | Reads your balance straight away |
| Add **Game daily task**: Zaff's battlestaves | Shows done/not done for today |
| Log out and back in, or switch account | Each account keeps its own goals |
| Turn the plugin off and on (Configuration panel) | Sidebar button disappears and comes back; goals kept |

**What's new in 1.2.1** (the 1.2 list you accepted)

**1.2.1-fix1:** dragging a card by its title, icon or grey text now moves it (before, only the blue line moved).

**1.3.2** (your notes from testing 1.3.1)

Several files changed, so do the dev branch steps above and delete the old **src** folder first. Test in your
"Steady Goals test" RuneLite profile.

| # | Added in | Try this | You should see |
|---|---|---|---|
| T27 | 1.3.2 | **+ Add goal** | The form opens **inside the side panel** (labels above each box), with **Save** and **Cancel** at the bottom. Click the game: the form stays open and the game works normally |
| T28 | 1.3.2 | In that form, click **Save** with no quest picked | A red message under the form says what's missing; nothing is lost |
| T29 | 1.3.2 | Right-click a card > **Edit...** | The edit form opens in the panel too; **Cancel** goes back to your cards |
| T30 | 1.3.2 | Tracks **Quest / miniquest**, open the Quest box | Quests you've finished aren't listed. Rag and Bone Man III, The Graveyard and the other new quests are there |
| T31 | 1.3.2 | Pick **Rag and Bone Man III** with requirements ticked | Its missing requirements are added (Slayer 58 and its quests) |
| T32 | 1.3.2 | Right-click Rag and Bone Man III in the Quest list | **Add a goal to Steady Goals** is there now |
| T33 | 1.3.2 | Tracks **Achievement diary**, open the Diary box | Regions A to Z (Ardougne, Desert, Falador...), each Easy, Medium, Hard, Elite. Tiers you've claimed aren't listed |
| T34 | 1.3.2 | In game, open the Achievement Diaries list (quest tab) and right-click a region | **Add a goal to Steady Goals** opens the form with that region's next unclaimed tier picked. If the option doesn't appear, tell me what the right-click menu says |
| T35 | 1.3.2 | Add a **Combat level** goal above your level and click the card to open it | "To get there: +3 Attack or Strength, or +5 Defence or Hitpoints..." |
| T36 | 1.3.2 | Drag a card above the top card on Home | The blue line shows above the top card |
| T37 | 1.3.2 | **Groups** tab, click the group box | The whole list opens and stays open while you move the mouse; typing narrows it; picking one shows it |
| T38 | 1.3.2 | Hover over card descriptions and bars | Hover text only on text cut off with "..." (not on lines that fit) |
| T39 | 1.3.2 | A Miscellania goal before visiting | The bar says "Visit Miscellania to check" (or the full text if it fits) |
| T40 | 1.3.2 | **ToG** tab after making a task with **Create task?** | That skill's button now says **Edit task?** and opens the task's edit form |
| T41 | 1.3.2 | Look at your cards | Outline and bar by type: daily grey, custom goals tan, quests blue, diaries green, ToG light grey with a green box around the bowl. Red shade when behind, green when ahead. Favorites: gold star and gold title, no gold outline |
| T42 | 1.3.2 | Plugin settings > **Colours** | New Custom goals, Quests, Achievement diaries and Tears of Guthix colours; changing one recolours those cards |
| T43 | 1.3.2 | **Filter ▾** | New **ToG tasks**, **Quests** and **Diaries** choices |

**Still to test from 1.3.1:** T7, T8, T12, T15, T23 and T26 (see the 1.3.1 table below).

**1.3.1** (quests, miniquests and achievement diaries, plus B1, B3, S2, S3, S5, S7, S11, S12)

New files were added (a `quest` folder and a few more), so do step 2 above and delete the old **src** folder
first. Export your goals before you start (**...** > **Export goals to file...**).

The quest and diary requirements come from the Quest Helper plugin's data (copied into Steady Goals, so nothing is
looked up online). A diary goal counts as done when you **claim the reward** from the diary NPC, which is how the
game marks a finished tier.

| # | Try this | You should see |
|---|---|---|
| T1 | **+ Add goal**, Tracks **Quest / miniquest**, click the Quest box | The whole A to Z list opens. Type `mm2`: Monkey Madness II is left |
| T2 | Pick a quest you haven't done that needs other quests and skills (e.g. Monkey Madness II), leave **Add missing requirements** ticked, save | The quest goal plus one goal for each requirement you don't have yet (e.g. "Agility level 55", "Monkey Madness I"). Requirements you already have are skipped. Items are never added |
| T3 | Look at the new quest card | It's in **Locked** with "Not started, X of Y requirements done" |
| T4 | **Groups** tab | A group named after the quest holding all of it, and a group for each sub-quest that has its own missing requirements (e.g. "Monkey Madness I") |
| T5 | Add a second quest that shares a requirement with the first (same skill level or same quest) | The shared requirement isn't added twice: the existing goal is used and joins the new group too |
| T6 | A skill requirement that can be boosted | Its card says "(boostable)" |
| T7 | Start a quest that has a goal, then finish it | The card changes to "Started", then completes by itself (within a minute at most) |
| T8 | A quest that needs another quest only **started** | The requirement goal is named "Start <quest>" and completes when you start it |
| T9 | Add a miniquest (e.g. Enter the Abyss) | Works the same as a quest |
| T10 | In game, open the Quest list and right-click a quest | **Add a goal to Steady Goals** opens the form with that quest picked |
| T11 | Tracks **Achievement diary**, pick a tier you haven't done (e.g. Ardougne Medium) | One goal for the tier, plus its missing skills and quests in an "Ardougne Medium diary" group. It doesn't ask for the lower tier |
| T12 | Claim a diary reward from the diary NPC (if you have one ready) | That tier's goal completes |
| T13 | Tracks **Quest points**, type 200 | Reads your quest points right away and completes at 200 |
| T14 | Tracks **Combat level**, type a level above yours | Shows your combat level now, and completes when you reach it |
| T15 | Add a quest goal while logged out | It's saved; its requirement goals appear when you log in |
| T16 | Search `ds2`, `cox`, `rc` or `con` | Finds goals for Dragon Slayer II, Chambers of Xeric, Runecraft and Construction |
| T17 | **+ Add goal** | Every drop-down (Skill, Boss, Task, Points, Quest...) starts empty |
| T18 | Edit a goal and click its drop-down | The whole list opens with the current choice highlighted and its text selected; typing filters |
| T19 | **Change...** (icon) | A new **Icons** tab (Quests, Achievement diaries, Combat and other game icons). On **Items**, `dragon defender` or `fire cape` (untradeable) can be found |
| T20 | A ToG goal's card | The small stone bowl is lighter, easier to see on the dark card |
| T21 | **ToG** tab | Skill icons in the skill drop-down and beside each skill to catch up |
| T22 | Look at collapsed cards | The grey description is one line, with short names (Con, lvl, Corp, reqs...). Hover shows the whole text; click the card to see it in full |
| T23 | **B1**: finish a daily task, switch to another account and back | The finished task stays finished (it doesn't flash back to not done) |
| T24 | **B3**: Miscellania approval goal, check it in Miscellania at 100%, then leave | Done for today. On a later day, away from Miscellania, it says "Not done (approx. N%)" and the number drops each day |
| T25 | **B3**: a Miscellania goal on an account that hasn't been to Miscellania since the update | "Not done (visit Miscellania to check)" |
| T26 | Add **Recipe for Disaster** (if not done) | Each subquest you haven't finished is its own goal (e.g. "Recipe for Disaster - Pirate Pete"), shown as "RFD - Pirate Pete" on collapsed cards |

**1.2.5** (fixes the Plugin Hub reviewer asked for)

RuneLite now wants plugins to save and open files through its own safe file tool, and to use its named game
values instead of raw numbers. Only three places changed: Export, Import, and three numbers (the stone bowl
picture, the Skills tab, and quest points). Everything else is the same as 1.2.2.

| # | Try this | You should see |
|---|---|---|
| T1 | **...** > **Export goals to file...** | A save window named "Export goals", showing only .json files, with the name `steady-goals-<today>.json` filled in |
| T2 | Click **Save** | "Saved your goals to steady-goals-<today>.json." The file is in the folder you picked |
| T3 | Export again to the same name | It asks "... already exists. Replace it?". **No** stops; **Yes** saves |
| T4 | Export and type a name without `.json` (e.g. `test`) | The file is saved as `test.json` |
| T5 | **...** > **Import goals from file...**, pick the file from T2 | "The file has N goals" with Add / Replace / Cancel |
| T6 | Choose **Add to my goals** | "No new goals: you already had all of them." |
| T7 | Delete one goal, import the same file again, choose **Add** | "Imported 1 goal." and it's back |
| T8 | **...** > **Restore a backup...** | Same list of backups as before |
| T9 | Look at a ToG goal's card | The small stone bowl is still under the skill icon |
| T10 | Right-click a skill in the in-game Skills tab | "Add a goal to Steady Goals" is still there |
| T11 | ToG tab | The quest point check (QP since your last visit) still shows the right number |

**1.2.2** (code clean-up)

Nothing should look or work differently: the code was tidied and split into smaller files. New files appeared
(for example `TogView.java` and `CardMenu.java`), so do step 2 above and delete the old **src** folder first.
A quick check of the parts that moved:

| Try this | You should see |
|---|---|
| Switch between Home, Groups, Archive and ToG | Each tab looks the same as in fix3 |
| Drag a card, and right-click > **Move to top** / **Move to bottom** (also with a Filter or Search on) | Cards move as before; hidden tasks keep their places |
| Click Future / Locked / Completed today headings | They collapse and expand |
| Right-click cards: Edit, Set current KC, Mark complete / Undo, Archive, Delete, and the overdue options | Same menus and messages as before |
| Groups tab: pick a group, **...** > New / Rename / Delete group | Same as before |
| ToG tab: change the skill, **Set...** a date, **Create task?** | Same as before |
| Finish a daily task with the panel open, and another with it closed | Sparkle, then it moves to Completed today (the closed one sparkles when you open the panel) |
| Search box and Filter ▾ | Same results as before |

**1.2.1-fix3** (your notes from testing fix2)

| Try this | You should see |
|---|---|
| **+ Add goal**, click the **Boss** box (not just its arrow) | The list opens. Same for the Skill, Task and Points boxes |
| **+ Add goal** > **Change...** (icon) > **Bosses** tab, type `vork` | Only Vorkath is left |
| **+ Add goal**, leave Number of days empty and click the **Due date** button | The calendar opens; picking a date fills in the days |
| First goal form after starting RuneLite, Tracks = Boss KC with no boss picked | The plain plugin icon, not Abyssal Sire |
| ToG > **Create task?** | The name has no "(ToG)"; a small stone bowl sits under the skill icon (hover: "Tears of Guthix goal"). Goals made before fix3 keep their old names |
| Expand a goal with a due date | The dashed line on the chart has its amount (e.g. "23.4k XP") on the left |
| Type a ToG last visit with **Set...**, then play Tears of Guthix | When Juna's XP arrives, Last visit changes to today |
| Walk into Juna's cave and out without playing | Last visit doesn't change |
| Switch to another account | Its Last visit isn't set to today by mistake |

**1.2.1-fix2** (your notes from testing 1.2.1)

| Try this | You should see |
|---|---|
| **+ Add goal** | No tick box: Number of days is empty and Due date says **No due date**. "Repeat" now says **One-time goal** |
| Save a goal without days or a date | A message: it has no due date and goes in **Future**, with a **Do not show this message again** box |
| Tick that box and add another undated goal | No message |
| Type days or pick a date, then click **✕** next to the date | Back to no due date |
| ToG > **Create task?** | Due the day **before** Tears of Guthix is ready |
| ToG skill drop-down | A to Z |
| Search `zulrah` (or a skill or points name) | Also finds goals that track it, whatever their name |
| Hover over a long title cut short with "..." | Shows the whole name |
| A favorite that's behind, ahead or overdue | Gold outline, but the card keeps its red or green shade |

Before you start: export your goals (**...** > **Export goals to file...**). 1.2.1 reads 1.1.6 goals as they are,
but it's a big update. The old **view box** and **Sort** button are gone; your goals keep the order they had.

| Try this | You should see |
|---|---|
| **+ Add goal**, Skill XP | No days or due date filled in, and **Day resets at** says **Local midnight** |
| Save it without days or a date | It goes in the **Future** section near the bottom of Home, with an "overall" bar (e.g. 0 / 200k XP overall) |
| Gain some XP, then right-click it > **Edit...**, Days left `4` | What's left becomes the goal: e.g. 150k left over 4 days = 37.5k a day |
| Edit a dated goal and click **✕** next to the date | It moves back to Future with what's left as the goal |
| A goal past its due date (or set one to 1 day and wait a day) | Slight red shade, "overdue". Right-click: **Due tomorrow**, **Suggested extension**, **Rebuild...**, **Mark as missed...** |
| **Suggested extension** on a goal with no progress in the last 7 days | Greyed out; hover says "Average daily rate unknown" |
| **Rebuild...**, 3 days | What's left spread over 3 days (300k left = 100k a day) |
| **Mark as missed...** | Asks first, then moves it to **Archive > Missed** (right-click > **Restore (try again)** brings it back) |
| Right-click any goal > **Mark complete** | It's done (and counts as done for anything that requires it). **Undo complete** reopens it |
| Card done for today | About half grey (not fully grey). Done and ahead, or finished before its due date: slight green shade |
| **Filter ▾** | All, Favorites, Long-term, Skills, Bosses, Points, Game dailies, Manual, Daily tasks, or one Group. Remembered after closing RuneLite |
| Type in **Search** | Only cards whose name matches |
| **Long-term** filter | Goals due in more than 3 days, or with no date (change the 3 in the plugin settings) |
| Right-click a card > **Move to top** / **Move to bottom** | Moves within its section |
| **+ Add goal** > **Groups** > **New group...** "Barrows prep" | The card shows "· Barrows prep"; the **Groups** tab shows it with "0 / 1 done" |
| Put one goal in two groups | One card on Home, shown in both groups' tabs and counts |
| **Groups** tab > **...** > **Delete group...** | A warning saying how many goals are only in that group (those are deleted); goals also in another group stay |
| Edit a goal > **Requires** > tick another goal | It moves to **Locked**, greyed, "Locked: needs …", and makes no progress. Once the other goal is done it unlocks; a "+X" goal counts from that moment |
| Make goal A require B, then try to make B require A | Refused: "That would make a loop" |
| **+ Add goal** > Tracks **Completion (when its requirements are done)**, tick 2 goals under Requires | A card "0 / 2 requirements done" that completes itself when both are done |
| Turn on chat reminders (plugin settings > Notifications: **Due tomorrow in Chat Box**, **Overdue in Chat Box**) | A chat message the day before a goal is due, and when it becomes overdue (once each) |
| In game, open the **Skills** tab and right-click a skill | **Add a goal to Steady Goals** opens the add form with that skill picked |
| **ToG** tab, pick the skill you want Tears of Guthix to train | Skills with less XP are listed with the XP each needs (+1). **Create task?** makes a goal due at your next visit |
| ToG tab before going | A red line if you haven't gained 100k total XP or 1 quest point since your last visit |
| Visit the Tears of Guthix cave | Last visit updates by itself when you leave. **Set...** lets you type a visit the plugin missed |
| Finish a task with the panel open | A short gold sparkle on the card, then it moves to Completed today |
| Finish a task with the panel closed, then open it | It's still where it was, sparkles, then moves |

**What's new in 1.1.6** (your requests from testing 1.1.5)

| Try this | You should see |
|---|---|
| **+ Add goal**, pick **Boss KC** > Zulrah, set a due date | The box is called **Kills to get**. Type `50`: the goal is 50 more kills by that date. If RuneLite knows you're on 300 KC, the card shows 300 / 350 KC |
| A Boss KC goal for a boss RuneLite doesn't know yet | It waits, and counts from your KC the first time it sees it (kill message, `!kc`, or Boss Kill Log) |
| A KC goal you made in 1.1.5 or earlier | Unchanged: it keeps its total target, and the edit box says "KC goal (total)" |
| Right-click a daily task that isn't done > **Mark complete for today** | It moves to "Completed today". Right-click again > **Undo complete for today** puts it back |
| The next day | The daily is back in your list as not done; the history chart shows the day you marked as done |
| Right-click a daily task > **Archive (stop repeating)...** | Asks first, then moves it and its history to the **Archive** tab |
| A deadline goal where you did more than today's amount | In "Completed today" it has a faint green tint; one that's just done is plain grey |
| Look anywhere in the panel | "Favorite" is spelt the American way. Your stars and favorite colour setting are kept |

**1.1.5** = the 1.1.4 clean-up plus a fix: Boss KC from RuneLite (`!kc`, Boss Kill Log, kill messages) now also
matches bosses whose names differ slightly, such as **Barrows** (RuneLite calls it "Barrows Chests"),
**The Leviathan** and **The Whisperer**. Waiting KC goals also pick up a remembered KC when you log in.

**Look and icons (new in 1.1.3)**

| Try this | You should see |
|---|---|
| Open the panel with your existing goals | Each card has an icon on the left, a bold title and a grey line such as "Mining XP, due Sat Dec 12". Rounded, softly shaded cards; behind / ahead / favorite cards have a faint red / green / gold tint |
| **+ Add goal**, pick Skill XP > Woodcutting | The **Icon** row shows the Woodcutting icon. Switching to Boss KC > Vorkath shows the Vorkath hiscore icon |
| Click **Change...** next to Icon | A window with **Skills**, **Bosses** and **Items** tabs. On Items, type `rune` and pick any item; the card uses it after you save |
| Edit the goal again, **Change...** > **Use default** | The card goes back to the default icon |
| A game daily (e.g. Zaff's battlestaves) | Shows the item (battlestaff) as its icon |
| A task that's done for today | Its icon is faded grey |
| Hover over a card | It lightens slightly |

**Data safety checks (new in 1.1.2)**

| Try this | You should see |
|---|---|
| Start 1.1.2 with goals you made in 1.1.1 | All your goals are still there, no warning |
| **...** > **Export goals to file...**, save it | A `steady-goals-<date>.json` file; message "Saved your goals to ..." |
| Delete a test goal, then **...** > **Import goals from file...**, pick that file, choose **Add to my goals** | Only the deleted goal comes back ("Imported 1 goal.") |
| **...** > **Restore a backup...** | A list such as "Before plugin update" and "Before last import/restore", with dates and goal counts |
| Pick "Before last import/restore" and click OK | Your goals go back to how they were before the import |

You should normally never see a red warning box at the top of the panel. If you do, don't click anything else:
click **...** > **Export goals to file...**, then send me the file and a screenshot.

**Run the automatic tests** (optional): Gradle panel > **Tasks > verification > test**.

---

## Part 4. Submit to the Plugin Hub (when you're happy with it)

All of this happens on the GitHub website. You only change one small file in RuneLite's list; your code stays in
your own repository.

**A. Before you start (check once)**

1. Your latest version is committed and pushed in GitHub Desktop (Part 2), and it runs fine in IntelliJ.
2. Open `runelite-plugin.properties` in your repository on github.com and check it has these lines:
   - `support=https://github.com/Mully5/Steady-Goals`
   - `build=standard` (tells RuneLite to build it with their standard setup; we use no extra libraries, which
     also makes the review quicker)
3. Your repository is public, and has the `LICENSE` and `README.md` files (it does).

**B. Copy your latest commit ID**

4. Open https://github.com/Mully5/Steady-Goals. Above the file list on the right, click the **clock icon / "N commits"** link.
5. Next to the newest commit, click the **copy** icon (two squares). That copies the full 40-character commit ID.
   Paste it into Notepad for now.

**C. Add your plugin to RuneLite's list**

6. Go to https://github.com/runelite/plugin-hub and click **Fork** (top right), then **Create fork**.
   This makes your own copy of RuneLite's list at `github.com/Mully5/plugin-hub`.
7. In your fork, click the **plugins** folder.
8. Click **Add file > Create new file**. Name it `steady-goals` (no extension) and paste in these two lines,
   putting your commit ID from step 5 on the second line:
   ```
   repository=https://github.com/Mully5/Steady-Goals.git
   commit=PASTE_THE_40_CHARACTER_COMMIT_ID
   ```
9. Click **Commit changes...**, choose **Create a new branch for this commit** (call it `steady-goals`), and click
   **Propose changes**.
10. On the next page, check it says it's comparing **your fork's branch** to **runelite/plugin-hub master**
    (if not, click **compare across forks** and pick them). Click **Create pull request**.
11. Give it a title like `Add Steady Goals` and a short description, for example:
    *Steady Goals turns long goals (XP, boss KC, minigame points) into daily amounts with due dates, and tracks
    daily tasks. Read-only: it never clicks or automates anything.* End the description with the line
    `Generated-by: Claude Code` (RuneLite asks for it when AI helped write the code). Then click **Create pull request**.

**D. After you submit**

12. At the bottom of the pull request, two automatic checks run: **build** and **RuneLite Plugin Hub Checks**.
    A green tick means fine. If either shows a red X (or the second says "Changes are needed"), paste me what it says.
13. Then a RuneLite maintainer reviews it: is it safe, does it follow Jagex's rules, is it a feature they've rejected
    before. There's no set time; it can take days to a few weeks. Don't close the pull request while you wait.
14. If a reviewer asks for a change, paste their comment to me. I make the fix, then:
    - Update your project with the new zip and push it (Part 2, "Updating to a new version").
    - Copy the new commit ID (step 4 and 5 above).
    - Go to `github.com/Mully5/plugin-hub`, switch the branch drop-down (top left, says `master`) to
      **steady-goals**, open **plugins > steady-goals**, click the pencil, replace the `commit=` line with the new
      ID and click **Commit changes...** > **Commit directly to the steady-goals branch** > **Commit changes**.
    - The same pull request updates itself and the checks run again. Don't open a new pull request.
    - RuneLite asks that pull requests for code written with AI help end with an attribution line. Add it once: open the pull request, click **...** at the top right of your first comment >
      **Edit**, add `Generated-by: Claude Code` on its own line at the bottom, and click **Update comment**.
15. When it's merged, Steady Goals appears in RuneLite's **Plugin Hub** for everyone.

**Keep working while you wait:** carry on with new versions in your own repository as normal. Users only ever get
the exact commit named in that file.

**Updating the plugin later (after it's merged):** push your changes, copy the new commit ID, then go to your
plugin-hub fork. If GitHub says your fork is behind, click **Sync fork** first. Open `plugins/steady-goals`, click
the pencil, replace the `commit=` line, commit to a **new branch**, and create a new pull request the same way.

---

## Part 5. Plugin Hub pitfalls (what reviewers check)

This plugin already follows all of these. They matter when we add features.

- **Nothing that plays for you.** No clicking, typing, menu changes that give an advantage, or anything against
  Jagex's third-party client rules. This plugin only reads stats, varbits and chat messages.
- **Clean shutdown.** Turning the plugin off must undo everything turning it on did (sidebar button, overlays,
  listeners, timers). Here, shutdown saves, clears the list and removes the sidebar button.
- **Right thread.** Game data is read on RuneLite's client thread; the panel is only changed on the Swing (UI) thread.
- **Performance.** Nothing heavy runs every game tick. Goals are saved once a minute, not on every XP drop.
- **Use what RuneLite provides** (its Gson, ConfigManager, chat manager) rather than making new ones.
- **No extra libraries, no network calls, no reflection, no running other programs.**
- **Files only through RuneLite's Filepath tool** (Export and Import use its file window), and named game values
  (`ItemID`, `InterfaceID`, `VarPlayerID`...) instead of raw numbers.
- **License.** Public repository with the BSD 2-Clause license (Part 2, step 5).
- **Not a duplicate.** A "Goal Tracker" plugin already exists, so the description makes clear what's different:
  daily targets, due dates and game dailies.
- **No secrets in the repository.** Never add passwords or files from your `.runelite` folder.
