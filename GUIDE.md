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
8. Pick `steady-goals` from the list. Note the **Local path** (for example
   `C:\Users\you\Documents\GitHub\steady-goals`) and click **Clone**.

**Add the plugin files**

9. Right-click `steady-goals-v1.1.zip` and choose **Extract All**.
10. Open the extracted folder, then the `steady-goals` folder inside it.
11. Select everything in it (**Ctrl+A**), copy (**Ctrl+C**), open the folder from step 8, and paste (**Ctrl+V**).
    If Windows asks about `LICENSE`, choose **Replace**.
12. In that folder, right-click `runelite-plugin.properties` > **Open with > Notepad** and change two lines:
    - `author=` the name you want shown on the Plugin Hub.
    - `support=https://github.com/YOUR_GITHUB_NAME/steady-goals` (put your GitHub username in).
    Save and close.

**Upload (commit and push)**

13. Back in GitHub Desktop, the left side now lists all the new files.
14. At the bottom left, type a summary such as `First version`, then click **Commit to main**.
15. Click **Push origin** at the top. Refresh your repository page on github.com: the files are there.

Every later change works the same way: change files in that folder, then **Commit** and **Push** in GitHub Desktop.

**Updating to a new version I send you**

1. Close the test copy of RuneLite if it's open.
2. In your `steady-goals` folder, delete the **src** folder (new versions can remove or rename files, and this clears the old ones).
3. Extract the new zip and copy everything from its inner `steady-goals` folder into yours, choosing **Replace** for every file.
4. If you had changed `author=` or `support=` in `runelite-plugin.properties`, put your values back (the new file has placeholders).
5. In GitHub Desktop, commit (e.g. `Update to 1.1.1`) and **Push origin**.
6. In IntelliJ, if a small elephant icon with a refresh arrow appears, click it to reload, then run again.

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
| Click the card's ▸ arrow | "… due today" on the top bar, goal-only progress bar (e.g. 12k / 50k), "x d left" and the chart |
| Click the ☆ star | Card moves to Favourites with a gold outline |
| Switch the view box to **Unlocked**, use ▲ / ▼ | A custom goal can now move above a daily task; done tasks stay in "Completed today" at the bottom |
| Click a group heading (By group view) | The group collapses / expands. "Completed today" starts collapsed |
| **Sort ▾** after moving something with the arrows | A warning that today's arrow moves will be undone |
| Add **Boss KC** goal, then open the in-game Adventure Log > Boss Kill Log (or type `!kc Barrows`) | KC fills in automatically if RuneLite knows it |
| Right-click a boss goal > **Set current KC** | Box is already filled with the KC RuneLite knows |
| Right-click a daily task > **Mark as finished** | It moves to the **Archive** tab with its history; right-click there to Restore |
| Add **Minigame / reward points** (Slayer, NMZ, Tithe Farm) | Reads your balance straight away |
| Add **Game daily task**: Zaff's battlestaves | Shows done/not done for today |
| Log out and back in, or switch account | Each account keeps its own goals |
| Turn the plugin off and on (Configuration panel) | Sidebar button disappears and comes back; goals kept |

**Run the automatic tests** (optional): Gradle panel > **Tasks > verification > test**.

---

## Part 4. Submit to the Plugin Hub (when you're happy with it)

All of this happens on the GitHub website.

**Copy your latest commit ID**

1. Open your repository page on github.com. Click the **clock icon / "N commits"** link near the top right of the file list.
2. Next to the newest commit, click the **copy** icon. That copies the full 40-character commit ID.

**Add your plugin to RuneLite's list**

3. Go to https://github.com/runelite/plugin-hub and click **Fork** (top right), then **Create fork**.
4. In your fork, click the **plugins** folder.
5. Click **Add file > Create new file**. Name it `steady-goals` (no extension) and paste in,
   with your username and the commit ID from step 2:
   ```
   repository=https://github.com/YOUR_GITHUB_NAME/steady-goals.git
   commit=PASTE_THE_40_CHARACTER_COMMIT_ID
   ```
6. Click **Commit changes...**, choose **Create a new branch for this commit**, and click **Propose changes**.
7. On the next page click **Create pull request**, fill in the short form it shows, and submit.
8. RuneLite's automatic build runs on your pull request. Then a reviewer looks at it, often within a few days to a few weeks.
   If either leaves a comment or a red X, paste it to me.

**Updating the plugin later:** push your changes (Part 2, steps 13 to 15), copy the new commit ID, then in your
plugin-hub fork open `plugins/steady-goals`, click the pencil (edit), replace the `commit=` line,
and create a new pull request the same way.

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
- **License.** Public repository with the BSD 2-Clause license (Part 2, step 5).
- **Not a duplicate.** A "Goal Tracker" plugin already exists, so the description makes clear what's different:
  daily targets, due dates and game dailies.
- **No secrets in the repository.** Never add passwords or files from your `.runelite` folder.
