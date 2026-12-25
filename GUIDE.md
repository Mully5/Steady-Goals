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
9. Open the plugin from the sidebar (the calendar icon) and try the tests in the Developer testing document.
   When you're done, close RuneLite with the window's **X** (not IntelliJ's red Stop button): a forced stop can
   lose the last few minutes of changes.

**If something goes wrong:** the **Run** window at the bottom of IntelliJ shows what happened. Copy the red
text (click in it, **Ctrl+A**, **Ctrl+C**) and paste it to me.

**What to test**

All tests (open ones first, with the full history by version), open bugs and open small updates are in the
[Developer testing document](https://claude.ai/artifact/1pxUaXSksc4ygM1vVAU1rc). Every test has its own number
(T1, T2...) so you can reply by number.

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

**E. Release a new version (after the first one is live)**

The whole cycle at a glance:

| Step | Where | Branch |
|---|---|---|
| Put each new zip in the project folder, commit and push (Part 2, dev branch steps) | GitHub Desktop | **dev** |
| Test it in IntelliJ, send me the results, repeat with the next patch zip | IntelliJ | **dev** |
| When a version passes: merge dev into main and push (step 16) | GitHub Desktop | **main** |
| New pull request into **runelite/plugin-hub** with the new commit ID (steps 17 to 22) | github.com | from your fork's branch |
| Switch back to dev for the next version (step 23) | GitHub Desktop | **dev** |

Do this once a new version has passed your tests in IntelliJ. Until the new pull request is merged, Plugin Hub
users keep the version they have; pushing to your own repository alone changes nothing for them.

16. **Merge dev into main.** In GitHub Desktop, switch the current branch to **main**. Click
    **Branch > Merge into current branch...**, pick **dev**, click **Merge**, then **Push origin**.
17. **Copy the commit ID.** On github.com/Mully5/Steady-Goals, check the branch drop-down says **main**, click the
    clock icon / "N commits" link, and copy the newest commit's full ID (step 5).
18. **Update your fork.** Open github.com/Mully5/plugin-hub. If it says your fork is behind, click
    **Sync fork > Update branch**.
19. **Change the commit line.** Open **plugins > steady-goals**, click the pencil, replace only the `commit=` value
    with the new ID, click **Commit changes...**, choose **Create a new branch**, name it like `steady-goals-1.5.1`
    and click **Propose changes**.
20. **Stop: don't use the page GitHub opens next.** After step 19 GitHub shows a pull request page inside *your own
    fork* (it says "wants to merge into **master** from ..." and the `master` there is **your** copy). A pull request
    there only changes your fork; RuneLite never sees it. If you already made one by mistake, see **F** below.
21. **Open the pull request on RuneLite's list instead.** Go to https://github.com/runelite/plugin-hub/compare
    and click **compare across forks**. Set the four boxes to:
    - **base repository:** `runelite/plugin-hub`  **base:** `master`
    - **head repository:** `Mully5/plugin-hub`  **compare:** your branch from step 19
    Check the top of the page says **runelite/plugin-hub** and that **Files changed** is 1 file, the
    `plugins/steady-goals` line with your new commit ID (if it shows more files, do step 18 again first).
    Click **Create pull request**, title it like `Update Steady Goals to 1.5.1`, write a short list of what's new,
    and end the description with exactly `Generated-by: Claude Code` (with the hyphen). Click **Create pull request**.
    The finished pull request's page should say "Mully5 wants to merge 1 commit into **runelite:master** from
    **Mully5:...**". If it says only `master` without `runelite:`, it's in your fork again: close it and redo this step.
22. Wait for the checks and the review as in steps 12 to 15. If a reviewer asks for changes, paste their comment
    to me; after the fix, push to main and update the `commit=` line on the **same** branch of your fork (step 14):
    the pull request updates itself.
23. Back in GitHub Desktop, switch to **dev** again for the next version's work.

**F. Fix: I opened the pull request in my own fork by mistake**

You'll know because the pull request is on `github.com/Mully5/plugin-hub/pull/...` and says "wants to merge into
**master** from ..." (not **runelite:master**). Nobody at RuneLite sees it. To fix it:

1. On that pull request, scroll to the bottom and click **Close pull request**. Never click **Merge pull request**
   there. (If you merged it already, that's OK: it only changed your fork. Carry on with step 2.)
2. Note the branch name shown after "from" (for example `Mully5-patch-2` or `steady-goals-1.5.1`).
3. Open this link in your browser, with your branch name in place of `BRANCH` at the end:
   `https://github.com/runelite/plugin-hub/compare/master...Mully5:plugin-hub:BRANCH`
4. Check the four boxes at the top: **base repository** `runelite/plugin-hub`, **base** `master`,
   **head repository** `Mully5/plugin-hub`, **compare** your branch. **Files changed** should be 1 file,
   `plugins/steady-goals`, with the new commit ID. If more files show, open github.com/Mully5/plugin-hub, click
   **Sync fork > Update branch**, and reload the link.
5. Click **Create pull request**, give it a title like `Update Steady Goals to 1.5.1` and a short list of what's new,
   end the description with exactly `Generated-by: Claude Code`, and click **Create pull request**.
6. Check the new page says "wants to merge 1 commit into **runelite:master** from **Mully5:BRANCH**". That one is in
   RuneLite's review queue.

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
