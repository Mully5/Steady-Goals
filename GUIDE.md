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
14. At the bottom left, type a **Summary** such as `First version` (required: the Commit button stays grayed out until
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

Every test has its own number (T1, T2...) so you can reply by number. Tests that are done are ~~crossed out~~.

- **Added in**: the version the test first appeared in.
- **Done in**: the version you confirmed it working in ("—" means still open).
- A test that was added in one version but done in a later one shows in both versions' tables.

Click a version's name to open or close its table (this works on GitHub; IntelliJ's preview shows them open).

### Open tests (all versions)

Everything still to test, newest first. 

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| T154 | 1.3.3 | — (retest in 1.3.5) | Open a few cards, then switch tabs; open some again and add or edit a goal; open some again and drag a card (or Move to top) | Each time, every opened card closes. Closing and reopening the side panel keeps them open (S1) |
| T156 | 1.3.4 | — (retest in 1.3.5) | **+ Add goal** > **Change...** (icon), move the mouse over icons on each tab (Skills, Bosses, Items, Icons) | The icon under the mouse gets a lighter background and border (S26) |
| T158 | 1.3.5 | — | **+ Add goal** > **Change...** (icon) > **Skills** tab | All 24 skills fit without a scroll bar (B11) |
| T159 | 1.3.5 | — | Add an achievement diary tier with **Add missing requirements** ticked, where a requirement is a quest | The quest requirement goals are green like the diary, not blue (B12). A quest you add yourself stays blue |
| T160 | 1.3.5 | — | Open a few cards, then **+ Add goal** > **Cancel**; open some again, right-click > **Edit...** > **Cancel** | The opened cards are closed each time (B13) |
| T161 | 1.3.5 | — | **+ Add goal** > Tracks **Minigame / reward points** > Slayer, **Points to gain** `100`, with a due date | If you have 250 points, the card shows 250 / 350 pts and isn't done; it completes when you reach 350 (S30). Points goals made before 1.3.5 keep their total target ("Points goal (total)" when edited) |
| T162 | 1.3.5 | — | **ToG** tab when you have skills to catch up before the next visit | Each skill is its own small card: icon, name and XP needed, with **Create task?** on the right. The outline is your ToG color once a task exists for it (S29) |
| T163 | 1.3.5 | — | Make a goal over several days (e.g. Woodcutting +300k XP, due in 5 days), train past today's amount, then open **Completed today** | The closed card shows the whole goal's bar, e.g. 190k / 300k XP (63%). Thin dark lines mark where each earlier day ended, today's part is brighter, and a thicker white mark shows where you are now (S21) |
| T164 | 1.3.5 | — | Click the **Dailies** tab, then the **Goals** tab (second row of tabs) | Dailies shows only every-day tasks, Goals only one-time goals, each with the search box but no Filter button. Dragging cards changes the same order as Home (S23) |
| T111 | 1.3.1 | — | Start a quest that has a goal, then finish it | The card changes to "Started", then completes by itself (within a minute at most) |
| T112 | 1.3.1 | — | A quest that needs another quest only **started** | The requirement goal is named "Start (quest name)" and completes when you start it |
| T116 | 1.3.1 | — | Claim a diary reward from the diary NPC (if you have one ready) | That tier's goal completes |
| T119 | 1.3.1 | — | Add a quest goal while logged out | It's saved; its requirement goals appear when you log in |
| T127 | 1.3.1 | — | **B1**: finish a daily task, switch to another account and back | The finished task stays finished (it doesn't flash back to not done) |
| T130 | 1.3.1 | — | Add **Recipe for Disaster** (if not done) | Each subquest you haven't finished is its own goal (e.g. "Recipe for Disaster - Pirate Pete"), shown as "RFD - Pirate Pete" on collapsed cards |
| T83 | 1.2.1-fix3 | — | Type a ToG last visit with **Set...**, then play Tears of Guthix | When Juna's XP arrives, Last visit changes to today |
| T84 | 1.2.1-fix3 | — | Walk into Juna's cave and out without playing | Last visit doesn't change |
| T85 | 1.2.1-fix3 | — | Switch to another account | Its Last visit isn't set to today by mistake |
| T45 | 1.2.1 | — | A goal past its due date (or set one to 1 day and wait a day) | Slight red shade, "overdue". Right-click: **Due tomorrow**, **Suggested extension**, **Rebuild...**, **Mark as missed...** |
| T46 | 1.2.1 | — | **Suggested extension** on a goal with no progress in the last 7 days | Grayed out; hover says "Average daily rate unknown" |
| T47 | 1.2.1 | — | **Rebuild...**, 3 days | What's left spread over 3 days (300k left = 100k a day) |
| T48 | 1.2.1 | — | **Mark as missed...** | Asks first, then moves it to **Archive > Missed** (right-click > **Restore (try again)** brings it back) |
| T65 | 1.2.1 | — | Visit the Tears of Guthix cave | Last visit updates by itself when you leave. **Set...** lets you type a visit the plugin missed |
| T32 | 1.1.5 | — | Boss KC goals for bosses with different names (Barrows, The Leviathan, The Whisperer) and other bosses | The KC is picked up from kill messages, `!kc` and the Boss Kill Log |
| T18 | 1.1.1 | — | Add **Boss KC** goal, then open the in-game Adventure Log > Boss Kill Log (or type `!kc Barrows`) | KC fills in automatically if RuneLite knows it (needs RuneLite's Chat Commands plugin on) |
| T19 | 1.1.1 | — | Kill a boss on mobile, then log in with the plugin | The KC updates on your next kill, or when you open the Boss Kill Log or type `!kc` (the game doesn't send KC at login) |
| T16 | 1.1 | — | Gain XP on mobile or another computer, then log in with the plugin | Skill goals catch up straight away and count it for that day |
| T17 | 1.1 | — | Earn Slayer, NMZ or Tithe Farm points on mobile, then log in with the plugin | Points goals catch up straight away |

### Tests by version (newest first)

<details open>
<summary><b>1.3.5</b> (9 tests, 9 open)</summary>

Fixes from your 1.3.4 test (B11, B12, B13), points goals as points to gain (S30), ToG catch-up skills as small cards (S29), day marks on multi-day goals done for today (S21) and the Dailies and Goals tabs (S23). Do the dev branch steps above and replace the whole **src** folder as usual.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| T158 | 1.3.5 | — | **+ Add goal** > **Change...** (icon) > **Skills** tab | All 24 skills fit without a scroll bar (B11) |
| T159 | 1.3.5 | — | Add an achievement diary tier with **Add missing requirements** ticked, where a requirement is a quest | The quest requirement goals are green like the diary, not blue (B12). A quest you add yourself stays blue |
| T160 | 1.3.5 | — | Open a few cards, then **+ Add goal** > **Cancel**; open some again, right-click > **Edit...** > **Cancel** | The opened cards are closed each time (B13) |
| T161 | 1.3.5 | — | **+ Add goal** > Tracks **Minigame / reward points** > Slayer, **Points to gain** `100`, with a due date | If you have 250 points, the card shows 250 / 350 pts and isn't done; it completes when you reach 350 (S30). Points goals made before 1.3.5 keep their total target ("Points goal (total)" when edited) |
| T162 | 1.3.5 | — | **ToG** tab when you have skills to catch up before the next visit | Each skill is its own small card: icon, name and XP needed, with **Create task?** on the right. The outline is your ToG color once a task exists for it (S29) |
| T163 | 1.3.5 | — | Make a goal over several days (e.g. Woodcutting +300k XP, due in 5 days), train past today's amount, then open **Completed today** | The closed card shows the whole goal's bar, e.g. 190k / 300k XP (63%). Thin dark lines mark where each earlier day ended, today's part is brighter, and a thicker white mark shows where you are now (S21) |
| T164 | 1.3.5 | — | Click the **Dailies** tab, then the **Goals** tab (second row of tabs) | Dailies shows only every-day tasks, Goals only one-time goals, each with the search box but no Filter button. Dragging cards changes the same order as Home (S23) |
| T154 | 1.3.3 | — | Open a few cards, then switch tabs; open some again and add or edit a goal; open some again and drag a card (or Move to top) | Each time, every opened card closes. Closing and reopening the side panel keeps them open (S1) |
| T156 | 1.3.4 | — | **+ Add goal** > **Change...** (icon), move the mouse over icons on each tab (Skills, Bosses, Items, Icons) | The icon under the mouse gets a lighter background and border (S26) |

</details>

<details open>
<summary><b>1.3.4</b> (16 tests, 1 open)</summary>

Small updates S26 and S27. Do the dev branch steps above and replace the whole **src** folder as usual. If you haven't tested 1.3.3 yet, its tests are still open below; test them on 1.3.4.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| T156 | 1.3.4 | — | **+ Add goal** > **Change...** (icon), move the mouse over icons on each tab (Skills, Bosses, Items, Icons) | The icon under the mouse gets a lighter background and border (S26) |
| ~~T157~~ | ~~1.3.4~~ | ~~1.3.4~~ | ~~**ToG** tab, after gaining 100k total XP or 1 quest point since your last visit~~ | ~~The "Condition met" line is green; before that, the "Not yet" line is red (S27)~~ |
| ~~T15~~ | ~~1.1~~ | ~~1.3.4~~ | ~~A goal running over several days~~ | ~~The daily amount changes as you fall behind "(+x)" or get ahead "(-x)", and the history chart fills in~~ |
| ~~T138~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~In game, open the Achievement Diaries list (quest tab) and right-click a region~~ | ~~One **Add a goal to Steady Goals** for each tier you haven't claimed (e.g. Ardougne Easy, Medium, Hard, Elite), Easy at the top. Each one opens the form with that tier picked. *(Failed in 1.3.2, reworked in 1.3.3.)*~~ |
| ~~T139~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~Add a **Combat level** goal above your level (no need to open the card)~~ | ~~Right away, a second gray line on the card: "To get there: +3 Attack or Strength, or +5 Defence or Hitpoints...". Hover shows the whole line; open the card to see it wrapped. *(Not seen in 1.3.2, reworked in 1.3.3.)*~~ |
| ~~T141~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~**Groups** tab, click the group box~~ | ~~The whole list opens and stays open while you move the mouse; typing narrows it; picking one shows it~~ |
| ~~T142~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~Hover over card descriptions and bars~~ | ~~Hover text only on text cut off with "..." (not on lines that fit)~~ |
| ~~T143~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~A Miscellania goal before visiting~~ | ~~The bar says "Visit Miscellania to check" (or the full text if it fits)~~ |
| ~~T147~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~**Filter ▾**~~ | ~~New **ToG tasks**, **Quests** and **Diaries** choices~~ |
| ~~T148~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~Drag a card above the top card on Home~~ | ~~A small gap between the blue line and the top card's border (the line no longer sits on it)~~ |
| ~~T149~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~Add a quest or diary tier you haven't done, with **Add missing requirements** ticked~~ | ~~Its skill, combat level and quest point requirement goals have a blue (quest) or green (diary) outline and bar, not tan. Goals made by 1.3.1 or 1.3.2 stay tan~~ |
| ~~T150~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~**+ Add goal**, Tracks **Boss KC** (then Skill XP and Points)~~ | ~~A label above every box, e.g. **Kills to get** and **Current KC**~~ |
| ~~T151~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~In the add form, change **Tracks** a few times~~ | ~~The RuneLite window keeps its size~~ |
| ~~T152~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~**+ Add goal** > **Change...** (icon) > **Skills** tab~~ | ~~3 columns in the same order as the in-game skills tab: Attack, Hitpoints, Mining across the top, Sailing bottom right (S4)~~ |
| ~~T153~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~Open a goal that has a due date and some days of progress~~ | ~~The daily amount sits in a small rounded tag at the left end of the dashed line on the chart (S6)~~ |
| ~~T155~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~Open the Tears of Guthix quest journal (quest list > Tears of Guthix)~~ | ~~The ToG tab's Last visit / Next visit match the days the journal gives. **Either way, write down the journal's exact wording about when you can play again and send it to me**, so the plugin can be matched to it (S8)~~ |

</details>

<details>
<summary><b>1.3.3</b> (10 tests, 1 open)</summary>

Fixes from your 1.3.2 test (B5 gap, B8, B9, B10 diary right-click, S25 requirement colors, S20 combat hint) plus S1, S4, S6 and S8. Several files changed, so do the dev branch steps above and delete the old **src** folder first. Test in your "Steady Goals test" RuneLite profile.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T148~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~Drag a card above the top card on Home~~ | ~~A small gap between the blue line and the top card's border (the line no longer sits on it)~~ |
| ~~T149~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~Add a quest or diary tier you haven't done, with **Add missing requirements** ticked~~ | ~~Its skill, combat level and quest point requirement goals have a blue (quest) or green (diary) outline and bar, not tan. Goals made by 1.3.1 or 1.3.2 stay tan~~ |
| ~~T150~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~**+ Add goal**, Tracks **Boss KC** (then Skill XP and Points)~~ | ~~A label above every box, e.g. **Kills to get** and **Current KC**~~ |
| ~~T151~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~In the add form, change **Tracks** a few times~~ | ~~The RuneLite window keeps its size~~ |
| ~~T152~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~**+ Add goal** > **Change...** (icon) > **Skills** tab~~ | ~~3 columns in the same order as the in-game skills tab: Attack, Hitpoints, Mining across the top, Sailing bottom right (S4)~~ |
| ~~T153~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~Open a goal that has a due date and some days of progress~~ | ~~The daily amount sits in a small rounded tag at the left end of the dashed line on the chart (S6)~~ |
| T154 | 1.3.3 | — | Open a few cards, then switch tabs; open some again and add or edit a goal; open some again and drag a card (or Move to top) | Each time, every opened card closes. Closing and reopening the side panel keeps them open (S1) |
| ~~T155~~ | ~~1.3.3~~ | ~~1.3.4~~ | ~~Open the Tears of Guthix quest journal (quest list > Tears of Guthix)~~ | ~~The ToG tab's Last visit / Next visit match the days the journal gives. **Either way, write down the journal's exact wording about when you can play again and send it to me**, so the plugin can be matched to it (S8)~~ |
| ~~T138~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~In game, open the Achievement Diaries list (quest tab) and right-click a region~~ | ~~One **Add a goal to Steady Goals** for each tier you haven't claimed (e.g. Ardougne Easy, Medium, Hard, Elite), Easy at the top. Each one opens the form with that tier picked. *(Failed in 1.3.2, reworked in 1.3.3.)*~~ |
| ~~T139~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~Add a **Combat level** goal above your level (no need to open the card)~~ | ~~Right away, a second gray line on the card: "To get there: +3 Attack or Strength, or +5 Defence or Hitpoints...". Hover shows the whole line; open the card to see it wrapped. *(Not seen in 1.3.2, reworked in 1.3.3.)*~~ |

</details>

<details>
<summary><b>1.3.2</b> (17 tests, 0 open)</summary>

Your notes from testing 1.3.1. Several files changed, so do the dev branch steps above and delete the old **src** folder first. Test in your
"Steady Goals test" RuneLite profile.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T131~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~**+ Add goal**~~ | ~~The form opens **inside the side panel** (labels above each box), with **Save** and **Cancel** at the bottom. Click the game: the form stays open and the game works normally~~ |
| ~~T132~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~In that form, click **Save** with no quest picked~~ | ~~A red message under the form says what's missing; nothing is lost~~ |
| ~~T133~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~Right-click a card > **Edit...**~~ | ~~The edit form opens in the panel too; **Cancel** goes back to your cards~~ |
| ~~T134~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~Tracks **Quest / miniquest**, open the Quest box~~ | ~~Quests you've finished aren't listed. Rag and Bone Man III, The Graveyard and the other new quests are there~~ |
| ~~T135~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~Pick **Rag and Bone Man III** with requirements ticked~~ | ~~Its missing requirements are added (Slayer 58 and its quests)~~ |
| ~~T136~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~Right-click Rag and Bone Man III in the Quest list~~ | ~~**Add a goal to Steady Goals** is there now~~ |
| ~~T137~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~Tracks **Achievement diary**, open the Diary box~~ | ~~Regions A to Z (Ardougne, Desert, Falador...), each Easy, Medium, Hard, Elite. Tiers you've claimed aren't listed~~ |
| ~~T138~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~In game, open the Achievement Diaries list (quest tab) and right-click a region~~ | ~~One **Add a goal to Steady Goals** for each tier you haven't claimed (e.g. Ardougne Easy, Medium, Hard, Elite), Easy at the top. Each one opens the form with that tier picked. *(Failed in 1.3.2, reworked in 1.3.3.)*~~ |
| ~~T139~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~Add a **Combat level** goal above your level (no need to open the card)~~ | ~~Right away, a second gray line on the card: "To get there: +3 Attack or Strength, or +5 Defence or Hitpoints...". Hover shows the whole line; open the card to see it wrapped. *(Not seen in 1.3.2, reworked in 1.3.3.)*~~ |
| ~~T140~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~Drag a card above the top card on Home~~ | ~~The blue line shows above the top card~~ |
| ~~T141~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~**Groups** tab, click the group box~~ | ~~The whole list opens and stays open while you move the mouse; typing narrows it; picking one shows it~~ |
| ~~T142~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~Hover over card descriptions and bars~~ | ~~Hover text only on text cut off with "..." (not on lines that fit)~~ |
| ~~T143~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~A Miscellania goal before visiting~~ | ~~The bar says "Visit Miscellania to check" (or the full text if it fits)~~ |
| ~~T144~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~**ToG** tab after making a task with **Create task?**~~ | ~~That skill's button now says **Edit task?** and opens the task's edit form~~ |
| ~~T145~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~Look at your cards~~ | ~~Outline and bar by type: daily gray, custom goals tan, quests blue, diaries green, ToG light gray with a green box around the bowl. Red shade when behind, green when ahead. Favorites: gold star and gold title, no gold outline~~ |
| ~~T146~~ | ~~1.3.2~~ | ~~1.3.2~~ | ~~Plugin settings > **Colors**~~ | ~~New Custom goals, Quests, Achievement diaries and Tears of Guthix colors; changing one recolors those cards~~ |
| ~~T147~~ | ~~1.3.2~~ | ~~1.3.4~~ | ~~**Filter ▾**~~ | ~~New **ToG tasks**, **Quests** and **Diaries** choices~~ |

</details>

<details>
<summary><b>1.3.1</b> (26 tests, 6 open)</summary>

Quests, miniquests and achievement diaries, plus B1, B3, S2, S3, S5, S7, S11, S12. New files were added (a `quest` folder and a few more), so do step 2 above and delete the old **src** folder
first. Export your goals before you start (**...** > **Export goals to file...**).

The quest and diary requirements come from the Quest Helper plugin's data (copied into Steady Goals, so nothing is
looked up online). A diary goal counts as done when you **claim the reward** from the diary NPC, which is how the
game marks a finished tier.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T105~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~**+ Add goal**, Tracks **Quest / miniquest**, click the Quest box~~ | ~~The whole A to Z list opens. Type `mm2`: Monkey Madness II is left~~ |
| ~~T106~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Pick a quest you haven't done that needs other quests and skills (e.g. Monkey Madness II), leave **Add missing requirements** ticked, save~~ | ~~The quest goal plus one goal for each requirement you don't have yet (e.g. "Agility level 55", "Monkey Madness I"). Requirements you already have are skipped. Items are never added~~ |
| ~~T107~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Look at the new quest card~~ | ~~It's in **Locked** with "Not started, X of Y requirements done"~~ |
| ~~T108~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~**Groups** tab~~ | ~~A group named after the quest holding all of it, and a group for each sub-quest that has its own missing requirements (e.g. "Monkey Madness I")~~ |
| ~~T109~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Add a second quest that shares a requirement with the first (same skill level or same quest)~~ | ~~The shared requirement isn't added twice: the existing goal is used and joins the new group too~~ |
| ~~T110~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~A skill requirement that can be boosted~~ | ~~Its card says "(boostable)"~~ |
| T111 | 1.3.1 | — | Start a quest that has a goal, then finish it | The card changes to "Started", then completes by itself (within a minute at most) |
| T112 | 1.3.1 | — | A quest that needs another quest only **started** | The requirement goal is named "Start (quest name)" and completes when you start it |
| ~~T113~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Add a miniquest (e.g. Enter the Abyss)~~ | ~~Works the same as a quest~~ |
| ~~T114~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~In game, open the Quest list and right-click a quest~~ | ~~**Add a goal to Steady Goals** opens the form with that quest picked~~ |
| ~~T115~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Tracks **Achievement diary**, pick a tier you haven't done (e.g. Ardougne Medium)~~ | ~~One goal for the tier, plus its missing skills and quests in an "Ardougne Medium diary" group. It doesn't ask for the lower tier~~ |
| T116 | 1.3.1 | — | Claim a diary reward from the diary NPC (if you have one ready) | That tier's goal completes |
| ~~T117~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Tracks **Quest points**, type 200~~ | ~~Reads your quest points right away and completes at 200~~ |
| ~~T118~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Tracks **Combat level**, type a level above yours~~ | ~~Shows your combat level now, and completes when you reach it~~ |
| T119 | 1.3.1 | — | Add a quest goal while logged out | It's saved; its requirement goals appear when you log in |
| ~~T120~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Search `ds2`, `cox`, `rc` or `con`~~ | ~~Finds goals for Dragon Slayer II, Chambers of Xeric, Runecraft and Construction~~ |
| ~~T121~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~**+ Add goal**~~ | ~~Every drop-down (Skill, Boss, Task, Points, Quest...) starts empty~~ |
| ~~T122~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Edit a goal and click its drop-down~~ | ~~The whole list opens with the current choice highlighted and its text selected; typing filters~~ |
| ~~T123~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~**Change...** (icon)~~ | ~~A new **Icons** tab (Quests, Achievement diaries, Combat and other game icons). On **Items**, `dragon defender` or `fire cape` (untradeable) can be found~~ |
| ~~T124~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~A ToG goal's card~~ | ~~The small stone bowl is lighter, easier to see on the dark card~~ |
| ~~T125~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~**ToG** tab~~ | ~~Skill icons in the skill drop-down and beside each skill to catch up~~ |
| ~~T126~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~Look at collapsed cards~~ | ~~The gray description is one line, with short names (Con, lvl, Corp, reqs...). Hover shows the whole text; click the card to see it in full~~ |
| T127 | 1.3.1 | — | **B1**: finish a daily task, switch to another account and back | The finished task stays finished (it doesn't flash back to not done) |
| ~~T128~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~**B3**: Miscellania approval goal, check it in Miscellania at 100%, then leave~~ | ~~Done for today. On a later day, away from Miscellania, it says "Not done (approx. N%)" and the number drops each day~~ |
| ~~T129~~ | ~~1.3.1~~ | ~~1.3.1~~ | ~~**B3**: a Miscellania goal on an account that hasn't been to Miscellania since the update~~ | ~~"Not done (visit Miscellania to check)"~~ |
| T130 | 1.3.1 | — | Add **Recipe for Disaster** (if not done) | Each subquest you haven't finished is its own goal (e.g. "Recipe for Disaster - Pirate Pete"), shown as "RFD - Pirate Pete" on collapsed cards |

</details>

<details>
<summary><b>1.2.5</b> (11 tests, 0 open)</summary>

Fixes the Plugin Hub reviewer asked for. RuneLite now wants plugins to save and open files through its own safe file tool, and to use its named game
values instead of raw numbers. Only three places changed: Export, Import, and three numbers (the stone bowl
picture, the Skills tab, and quest points). Everything else is the same as 1.2.2.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T94~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~**...** > **Export goals to file...**~~ | ~~A save window named "Export goals", showing only .json files, with the name `steady-goals-<today>.json` filled in~~ |
| ~~T95~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~Click **Save**~~ | ~~"Saved your goals to steady-goals-(today's date).json." The file is in the folder you picked~~ |
| ~~T96~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~Export again to the same name~~ | ~~It asks "... already exists. Replace it?". **No** stops; **Yes** saves~~ |
| ~~T97~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~Export and type a name without `.json` (e.g. `test`)~~ | ~~The file is saved as `test.json`~~ |
| ~~T98~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~**...** > **Import goals from file...**, pick the file from T2~~ | ~~"The file has N goals" with Add / Replace / Cancel~~ |
| ~~T99~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~Choose **Add to my goals**~~ | ~~"No new goals: you already had all of them."~~ |
| ~~T100~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~Delete one goal, import the same file again, choose **Add**~~ | ~~"Imported 1 goal." and it's back~~ |
| ~~T101~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~**...** > **Restore a backup...**~~ | ~~Same list of backups as before~~ |
| ~~T102~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~Look at a ToG goal's card~~ | ~~The small stone bowl is still under the skill icon~~ |
| ~~T103~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~Right-click a skill in the in-game Skills tab~~ | ~~"Add a goal to Steady Goals" is still there~~ |
| ~~T104~~ | ~~1.2.5~~ | ~~1.2.5~~ | ~~ToG tab~~ | ~~The quest point check (QP since your last visit) still shows the right number~~ |

</details>

<details>
<summary><b>1.2.2</b> (8 tests, 0 open)</summary>

Code clean-up. Nothing should look or work differently: the code was tidied and split into smaller files. New files appeared
(for example `TogView.java` and `CardMenu.java`), so do step 2 above and delete the old **src** folder first.
A quick check of the parts that moved:

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T86~~ | ~~1.2.2~~ | ~~1.2.2~~ | ~~Switch between Home, Groups, Archive and ToG~~ | ~~Each tab looks the same as in fix3~~ |
| ~~T87~~ | ~~1.2.2~~ | ~~1.2.2~~ | ~~Drag a card, and right-click > **Move to top** / **Move to bottom** (also with a Filter or Search on)~~ | ~~Cards move as before; hidden tasks keep their places~~ |
| ~~T88~~ | ~~1.2.2~~ | ~~1.2.2~~ | ~~Click Future / Locked / Completed today headings~~ | ~~They collapse and expand~~ |
| ~~T89~~ | ~~1.2.2~~ | ~~1.2.2~~ | ~~Right-click cards: Edit, Set current KC, Mark complete / Undo, Archive, Delete, and the overdue options~~ | ~~Same menus and messages as before~~ |
| ~~T90~~ | ~~1.2.2~~ | ~~1.2.2~~ | ~~Groups tab: pick a group, **...** > New / Rename / Delete group~~ | ~~Same as before~~ |
| ~~T91~~ | ~~1.2.2~~ | ~~1.2.2~~ | ~~ToG tab: change the skill, **Set...** a date, **Create task?**~~ | ~~Same as before~~ |
| ~~T92~~ | ~~1.2.2~~ | ~~1.2.2~~ | ~~Finish a daily task with the panel open, and another with it closed~~ | ~~Sparkle, then it moves to Completed today (the closed one sparkles when you open the panel)~~ |
| ~~T93~~ | ~~1.2.2~~ | ~~1.2.2~~ | ~~Search box and Filter ▾~~ | ~~Same results as before~~ |

</details>

<details>
<summary><b>1.2.1-fix3</b> (9 tests, 3 open)</summary>

Your notes from testing fix2.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T77~~ | ~~1.2.1-fix3~~ | ~~1.2.1-fix3~~ | ~~**+ Add goal**, click the **Boss** box (not just its arrow)~~ | ~~The list opens. Same for the Skill, Task and Points boxes~~ |
| ~~T78~~ | ~~1.2.1-fix3~~ | ~~1.2.1-fix3~~ | ~~**+ Add goal** > **Change...** (icon) > **Bosses** tab, type `vork`~~ | ~~Only Vorkath is left~~ |
| ~~T79~~ | ~~1.2.1-fix3~~ | ~~1.2.1-fix3~~ | ~~**+ Add goal**, leave Number of days empty and click the **Due date** button~~ | ~~The calendar opens; picking a date fills in the days~~ |
| ~~T80~~ | ~~1.2.1-fix3~~ | ~~1.2.1-fix3~~ | ~~First goal form after starting RuneLite, Tracks = Boss KC with no boss picked~~ | ~~The plain plugin icon, not Abyssal Sire~~ |
| ~~T81~~ | ~~1.2.1-fix3~~ | ~~1.2.1-fix3~~ | ~~ToG > **Create task?**~~ | ~~The name has no "(ToG)"; a small stone bowl sits under the skill icon (hover: "Tears of Guthix goal"). Goals made before fix3 keep their old names~~ |
| ~~T82~~ | ~~1.2.1-fix3~~ | ~~1.2.1-fix3~~ | ~~Expand a goal with a due date~~ | ~~The dashed line on the chart has its amount (e.g. "23.4k XP") on the left~~ |
| T83 | 1.2.1-fix3 | — | Type a ToG last visit with **Set...**, then play Tears of Guthix | When Juna's XP arrives, Last visit changes to today |
| T84 | 1.2.1-fix3 | — | Walk into Juna's cave and out without playing | Last visit doesn't change |
| T85 | 1.2.1-fix3 | — | Switch to another account | Its Last visit isn't set to today by mistake |

</details>

<details>
<summary><b>1.2.1-fix2</b> (31 tests, 0 open)</summary>

Your notes from testing 1.2.1. Also lists the 1.2.1 tests you confirmed while testing fix2.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T68~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~**+ Add goal**~~ | ~~No tick box: Number of days is empty and Due date says **No due date**. "Repeat" now says **One-time goal**~~ |
| ~~T69~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~Save a goal without days or a date~~ | ~~A message: it has no due date and goes in **Future**, with a **Do not show this message again** box~~ |
| ~~T70~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~Tick that box and add another undated goal~~ | ~~No message~~ |
| ~~T71~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~Type days or pick a date, then click **✕** next to the date~~ | ~~Back to no due date~~ |
| ~~T72~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~ToG > **Create task?**~~ | ~~Due the day **before** Tears of Guthix is ready~~ |
| ~~T73~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~ToG skill drop-down~~ | ~~A to Z~~ |
| ~~T74~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~Search `zulrah` (or a skill or points name)~~ | ~~Also finds goals that track it, whatever their name~~ |
| ~~T75~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~Hover over a long title cut short with "..."~~ | ~~Shows the whole name~~ |
| ~~T76~~ | ~~1.2.1-fix2~~ | ~~1.2.1-fix2~~ | ~~A favorite that's behind, ahead or overdue~~ | ~~Gold outline, but the card keeps its red or green shade~~ |
| ~~T41~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**+ Add goal**, Skill XP~~ | ~~No days or due date filled in, and **Day resets at** says **Local midnight**~~ |
| ~~T42~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Save it without days or a date~~ | ~~It goes in the **Future** section near the bottom of Home, with an "overall" bar (e.g. 0 / 200k XP overall)~~ |
| ~~T43~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Gain some XP, then right-click it > **Edit...**, Days left `4`~~ | ~~What's left becomes the goal: e.g. 150k left over 4 days = 37.5k a day~~ |
| ~~T44~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Edit a dated goal and click **✕** next to the date~~ | ~~It moves back to Future with what's left as the goal~~ |
| ~~T49~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Right-click any goal > **Mark complete**~~ | ~~It's done (and counts as done for anything that requires it). **Undo complete** reopens it~~ |
| ~~T50~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Card done for today~~ | ~~About half gray (not fully gray). Done and ahead, or finished before its due date: slight green shade~~ |
| ~~T51~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**Filter ▾**~~ | ~~All, Favorites, Long-term, Skills, Bosses, Points, Game dailies, Manual, Daily tasks, or one Group. Remembered after closing RuneLite~~ |
| ~~T52~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Type in **Search**~~ | ~~Only cards whose name matches~~ |
| ~~T53~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**Long-term** filter~~ | ~~Goals due in more than 3 days, or with no date (change the 3 in the plugin settings)~~ |
| ~~T54~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Right-click a card > **Move to top** / **Move to bottom**~~ | ~~Moves within its section~~ |
| ~~T55~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**+ Add goal** > **Groups** > **New group...** "Barrows prep"~~ | ~~The card shows "· Barrows prep"; the **Groups** tab shows it with "0 / 1 done"~~ |
| ~~T56~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Put one goal in two groups~~ | ~~One card on Home, shown in both groups' tabs and counts~~ |
| ~~T57~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**Groups** tab > **...** > **Delete group...**~~ | ~~A warning saying how many goals are only in that group (those are deleted); goals also in another group stay~~ |
| ~~T58~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Edit a goal > **Requires** > tick another goal~~ | ~~It moves to **Locked**, grayed, "Locked: needs …", and makes no progress. Once the other goal is done it unlocks; a "+X" goal counts from that moment~~ |
| ~~T59~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Make goal A require B, then try to make B require A~~ | ~~Refused: "That would make a loop"~~ |
| ~~T60~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**+ Add goal** > Tracks **Completion (when its requirements are done)**, tick 2 goals under Requires~~ | ~~A card "0 / 2 requirements done" that completes itself when both are done~~ |
| ~~T61~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Turn on chat reminders (plugin settings > Notifications: **Due tomorrow in Chat Box**, **Overdue in Chat Box**)~~ | ~~A chat message the day before a goal is due, and when it becomes overdue (once each)~~ |
| ~~T62~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~In game, open the **Skills** tab and right-click a skill~~ | ~~**Add a goal to Steady Goals** opens the add form with that skill picked~~ |
| ~~T63~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**ToG** tab, pick the skill you want Tears of Guthix to train~~ | ~~Skills with less XP are listed with the XP each needs (+1). **Create task?** makes a goal due at your next visit~~ |
| ~~T64~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~ToG tab before going~~ | ~~A red line if you haven't gained 100k total XP or 1 quest point since your last visit~~ |
| ~~T66~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Finish a task with the panel open~~ | ~~A short gold sparkle on the card, then it moves to Completed today~~ |
| ~~T67~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Finish a task with the panel closed, then open it~~ | ~~It's still where it was, sparkles, then moves~~ |

</details>

<details>
<summary><b>1.2.1</b> (27 tests, 5 open)</summary>

The 1.2 list you accepted. Before you start: export your goals (**...** > **Export goals to file...**). 1.2.1 reads 1.1.6 goals as they are,
but it's a big update. The old **view box** and **Sort** button are gone; your goals keep the order they had.

**1.2.1-fix1:** dragging a card by its title, icon or gray text now moves it (before, only the blue line moved).

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T41~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**+ Add goal**, Skill XP~~ | ~~No days or due date filled in, and **Day resets at** says **Local midnight**~~ |
| ~~T42~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Save it without days or a date~~ | ~~It goes in the **Future** section near the bottom of Home, with an "overall" bar (e.g. 0 / 200k XP overall)~~ |
| ~~T43~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Gain some XP, then right-click it > **Edit...**, Days left `4`~~ | ~~What's left becomes the goal: e.g. 150k left over 4 days = 37.5k a day~~ |
| ~~T44~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Edit a dated goal and click **✕** next to the date~~ | ~~It moves back to Future with what's left as the goal~~ |
| T45 | 1.2.1 | — | A goal past its due date (or set one to 1 day and wait a day) | Slight red shade, "overdue". Right-click: **Due tomorrow**, **Suggested extension**, **Rebuild...**, **Mark as missed...** |
| T46 | 1.2.1 | — | **Suggested extension** on a goal with no progress in the last 7 days | Grayed out; hover says "Average daily rate unknown" |
| T47 | 1.2.1 | — | **Rebuild...**, 3 days | What's left spread over 3 days (300k left = 100k a day) |
| T48 | 1.2.1 | — | **Mark as missed...** | Asks first, then moves it to **Archive > Missed** (right-click > **Restore (try again)** brings it back) |
| ~~T49~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Right-click any goal > **Mark complete**~~ | ~~It's done (and counts as done for anything that requires it). **Undo complete** reopens it~~ |
| ~~T50~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Card done for today~~ | ~~About half gray (not fully gray). Done and ahead, or finished before its due date: slight green shade~~ |
| ~~T51~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**Filter ▾**~~ | ~~All, Favorites, Long-term, Skills, Bosses, Points, Game dailies, Manual, Daily tasks, or one Group. Remembered after closing RuneLite~~ |
| ~~T52~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Type in **Search**~~ | ~~Only cards whose name matches~~ |
| ~~T53~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**Long-term** filter~~ | ~~Goals due in more than 3 days, or with no date (change the 3 in the plugin settings)~~ |
| ~~T54~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Right-click a card > **Move to top** / **Move to bottom**~~ | ~~Moves within its section~~ |
| ~~T55~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**+ Add goal** > **Groups** > **New group...** "Barrows prep"~~ | ~~The card shows "· Barrows prep"; the **Groups** tab shows it with "0 / 1 done"~~ |
| ~~T56~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Put one goal in two groups~~ | ~~One card on Home, shown in both groups' tabs and counts~~ |
| ~~T57~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**Groups** tab > **...** > **Delete group...**~~ | ~~A warning saying how many goals are only in that group (those are deleted); goals also in another group stay~~ |
| ~~T58~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Edit a goal > **Requires** > tick another goal~~ | ~~It moves to **Locked**, grayed, "Locked: needs …", and makes no progress. Once the other goal is done it unlocks; a "+X" goal counts from that moment~~ |
| ~~T59~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Make goal A require B, then try to make B require A~~ | ~~Refused: "That would make a loop"~~ |
| ~~T60~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**+ Add goal** > Tracks **Completion (when its requirements are done)**, tick 2 goals under Requires~~ | ~~A card "0 / 2 requirements done" that completes itself when both are done~~ |
| ~~T61~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Turn on chat reminders (plugin settings > Notifications: **Due tomorrow in Chat Box**, **Overdue in Chat Box**)~~ | ~~A chat message the day before a goal is due, and when it becomes overdue (once each)~~ |
| ~~T62~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~In game, open the **Skills** tab and right-click a skill~~ | ~~**Add a goal to Steady Goals** opens the add form with that skill picked~~ |
| ~~T63~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~**ToG** tab, pick the skill you want Tears of Guthix to train~~ | ~~Skills with less XP are listed with the XP each needs (+1). **Create task?** makes a goal due at your next visit~~ |
| ~~T64~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~ToG tab before going~~ | ~~A red line if you haven't gained 100k total XP or 1 quest point since your last visit~~ |
| T65 | 1.2.1 | — | Visit the Tears of Guthix cave | Last visit updates by itself when you leave. **Set...** lets you type a visit the plugin missed |
| ~~T66~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Finish a task with the panel open~~ | ~~A short gold sparkle on the card, then it moves to Completed today~~ |
| ~~T67~~ | ~~1.2.1~~ | ~~1.2.1-fix2~~ | ~~Finish a task with the panel closed, then open it~~ | ~~It's still where it was, sparkles, then moves~~ |

</details>

<details>
<summary><b>1.1.6</b> (8 tests, 0 open)</summary>

Your requests from testing 1.1.5.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T33~~ | ~~1.1.6~~ | ~~1.1.6~~ | ~~**+ Add goal**, pick **Boss KC** > Zulrah, set a due date~~ | ~~The box is called **Kills to get**. Type `50`: the goal is 50 more kills by that date. If RuneLite knows you're on 300 KC, the card shows 300 / 350 KC~~ |
| ~~T34~~ | ~~1.1.6~~ | ~~1.1.6~~ | ~~A Boss KC goal for a boss RuneLite doesn't know yet~~ | ~~It waits, and counts from your KC the first time it sees it (kill message, `!kc`, or Boss Kill Log)~~ |
| ~~T35~~ | ~~1.1.6~~ | ~~1.1.6~~ | ~~A KC goal you made in 1.1.5 or earlier~~ | ~~Unchanged: it keeps its total target, and the edit box says "KC goal (total)"~~ |
| ~~T36~~ | ~~1.1.6~~ | ~~1.1.6~~ | ~~Right-click a daily task that isn't done > **Mark complete for today**~~ | ~~It moves to "Completed today". Right-click again > **Undo complete for today** puts it back~~ |
| ~~T37~~ | ~~1.1.6~~ | ~~1.1.6~~ | ~~The next day~~ | ~~The daily is back in your list as not done; the history chart shows the day you marked as done~~ |
| ~~T38~~ | ~~1.1.6~~ | ~~1.1.6~~ | ~~Right-click a daily task > **Archive (stop repeating)...**~~ | ~~Asks first, then moves it and its history to the **Archive** tab~~ |
| ~~T39~~ | ~~1.1.6~~ | ~~1.1.6~~ | ~~A deadline goal where you did more than today's amount~~ | ~~In "Completed today" it has a faint green tint; one that's just done is plain gray~~ |
| ~~T40~~ | ~~1.1.6~~ | ~~1.1.6~~ | ~~Look anywhere in the panel~~ | ~~"Favorite" is spelt the American way. Your stars and favorite color setting are kept~~ |

</details>

<details>
<summary><b>1.1.5</b> (1 test, 1 open)</summary>

**1.1.5** = the 1.1.4 clean-up plus a fix: Boss KC from RuneLite (`!kc`, Boss Kill Log, kill messages) now also
matches bosses whose names differ slightly, such as **Barrows** (RuneLite calls it "Barrows Chests"),
**The Leviathan** and **The Whisperer**. Waiting KC goals also pick up a remembered KC when you log in.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| T32 | 1.1.5 | — | Boss KC goals for bosses with different names (Barrows, The Leviathan, The Whisperer) and other bosses | The KC is picked up from kill messages, `!kc` and the Boss Kill Log |

</details>

<details>
<summary><b>1.1.3</b> (7 tests, 0 open)</summary>

Look and icons.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T25~~ | ~~1.1.3~~ | ~~1.1.3~~ | ~~Open the panel with your existing goals~~ | ~~Each card has an icon on the left, a bold title and a gray line such as "Mining XP, due Sat Dec 12". Rounded, softly shaded cards; behind / ahead / favorite cards have a faint red / green / gold tint~~ |
| ~~T26~~ | ~~1.1.3~~ | ~~1.1.3~~ | ~~**+ Add goal**, pick Skill XP > Woodcutting~~ | ~~The **Icon** row shows the Woodcutting icon. Switching to Boss KC > Vorkath shows the Vorkath hiscore icon~~ |
| ~~T27~~ | ~~1.1.3~~ | ~~1.1.3~~ | ~~Click **Change...** next to Icon~~ | ~~A window with **Skills**, **Bosses** and **Items** tabs. On Items, type `rune` and pick any item; the card uses it after you save~~ |
| ~~T28~~ | ~~1.1.3~~ | ~~1.1.3~~ | ~~Edit the goal again, **Change...** > **Use default**~~ | ~~The card goes back to the default icon~~ |
| ~~T29~~ | ~~1.1.3~~ | ~~1.1.3~~ | ~~A game daily (e.g. Zaff's battlestaves)~~ | ~~Shows the item (battlestaff) as its icon~~ |
| ~~T30~~ | ~~1.1.3~~ | ~~1.1.3~~ | ~~A task that's done for today~~ | ~~Its icon is faded gray~~ |
| ~~T31~~ | ~~1.1.3~~ | ~~1.1.3~~ | ~~Hover over a card~~ | ~~It lightens slightly~~ |

</details>

<details>
<summary><b>1.1.2</b> (5 tests, 0 open)</summary>

Data safety checks.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T20~~ | ~~1.1.2~~ | ~~1.1.2~~ | ~~Start 1.1.2 with goals you made in 1.1.1~~ | ~~All your goals are still there, no warning~~ |
| ~~T21~~ | ~~1.1.2~~ | ~~1.1.2~~ | ~~**...** > **Export goals to file...**, save it~~ | ~~A `steady-goals-<date>.json` file; message "Saved your goals to ..."~~ |
| ~~T22~~ | ~~1.1.2~~ | ~~1.1.2~~ | ~~Delete a test goal, then **...** > **Import goals from file...**, pick that file, choose **Add to my goals**~~ | ~~Only the deleted goal comes back ("Imported 1 goal.")~~ |
| ~~T23~~ | ~~1.1.2~~ | ~~1.1.2~~ | ~~**...** > **Restore a backup...**~~ | ~~A list such as "Before plugin update" and "Before last import/restore", with dates and goal counts~~ |
| ~~T24~~ | ~~1.1.2~~ | ~~1.1.2~~ | ~~Pick "Before last import/restore" and click OK~~ | ~~Your goals go back to how they were before the import~~ |

</details>

<details>
<summary><b>1.1.1</b> (2 tests, 2 open)</summary>

Boss KC from RuneLite (needs RuneLite's Chat Commands plugin on).

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| T18 | 1.1.1 | — | Add **Boss KC** goal, then open the in-game Adventure Log > Boss Kill Log (or type `!kc Barrows`) | KC fills in automatically if RuneLite knows it (needs RuneLite's Chat Commands plugin on) |
| T19 | 1.1.1 | — | Kill a boss on mobile, then log in with the plugin | The KC updates on your next kill, or when you open the Boss Kill Log or type `!kc` (the game doesn't send KC at login) |

</details>

<details>
<summary><b>1.1</b> (17 tests, 2 open)</summary>

The basics.

| # | Added in | Done in | Try this | You should see |
|---|---|---|---|---|
| ~~T1~~ | ~~1.1~~ | ~~1.1~~ | ~~**+ Add goal**: Skill XP, type `wood` in the Skill box~~ | ~~The list filters to Woodcutting~~ |
| ~~T2~~ | ~~1.1~~ | ~~1.1~~ | ~~XP to gain `50k`, Number of days `3`~~ | ~~Due date updates to match; changing the date (calendar button) updates the days~~ |
| ~~T3~~ | ~~1.1~~ | ~~1.1~~ | ~~Tick **Start tomorrow?** and save~~ | ~~Card says "Starts tomorrow"; XP gained today doesn't count~~ |
| ~~T4~~ | ~~1.1~~ | ~~1.1~~ | ~~Add one without Start tomorrow, chop logs~~ | ~~Blue card's bar fills on every XP drop~~ |
| ~~T5~~ | ~~1.1~~ | ~~1.1~~ | ~~Click a card's icon, title or gray description~~ | ~~"… due today" on the top bar, goal-only progress bar (e.g. 12k / 50k), "x d left" and the chart~~ |
| ~~T6~~ | ~~1.1~~ | ~~1.1~~ | ~~Click the ☆ star~~ | ~~Gold outline; the card stays where it is (use **Filter ▾ > Favorites** to see only favorites)~~ |
| ~~T7~~ | ~~1.1~~ | ~~1.1~~ | ~~Drag a card up or down~~ | ~~A line shows where it will land; it stays there tomorrow too~~ |
| ~~T8~~ | ~~1.1~~ | ~~1.1~~ | ~~Click a section heading (Future, Locked, Completed today)~~ | ~~The section collapses / expands. "Completed today" starts collapsed~~ |
| ~~T9~~ | ~~1.1~~ | ~~1.1~~ | ~~Right-click a boss goal > **Set current KC**~~ | ~~Box is already filled with the KC RuneLite knows~~ |
| ~~T10~~ | ~~1.1~~ | ~~1.1~~ | ~~Right-click a daily task > **Archive (stop repeating)...**~~ | ~~After you confirm, it moves to the **Archive** tab with its history; right-click there to Restore~~ |
| ~~T11~~ | ~~1.1~~ | ~~1.1~~ | ~~Add **Minigame / reward points** (Slayer, NMZ, Tithe Farm)~~ | ~~Reads your balance straight away~~ |
| ~~T12~~ | ~~1.1~~ | ~~1.1~~ | ~~Add **Game daily task**: Zaff's battlestaves~~ | ~~Shows done/not done for today~~ |
| ~~T13~~ | ~~1.1~~ | ~~1.1~~ | ~~Log out and back in, or switch account~~ | ~~Each account keeps its own goals~~ |
| ~~T14~~ | ~~1.1~~ | ~~1.1~~ | ~~Turn the plugin off and on (Configuration panel)~~ | ~~Sidebar button disappears and comes back; goals kept~~ |
| ~~T15~~ | ~~1.1~~ | ~~1.3.4~~ | ~~A goal running over several days~~ | ~~The daily amount changes as you fall behind "(+x)" or get ahead "(-x)", and the history chart fills in~~ |
| T16 | 1.1 | — | Gain XP on mobile or another computer, then log in with the plugin | Skill goals catch up straight away and count it for that day |
| T17 | 1.1 | — | Earn Slayer, NMZ or Tithe Farm points on mobile, then log in with the plugin | Points goals catch up straight away |

</details>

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
