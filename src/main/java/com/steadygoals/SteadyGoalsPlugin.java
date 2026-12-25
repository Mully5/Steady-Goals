/*
 * Copyright (c) 2026, Mully
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.steadygoals;

import com.google.inject.Provides;
import com.steadygoals.data.DataStatus;
import com.steadygoals.data.GoalStore;
import com.steadygoals.data.SaveCodec;
import com.steadygoals.model.Goal;
import com.steadygoals.model.GoalDraft;
import com.steadygoals.model.GoalGroup;
import com.steadygoals.farming.FarmingRegion;
import com.steadygoals.farming.FarmingWorld;
import com.steadygoals.model.TogStatus;
import com.steadygoals.overlay.GoalsOverlay;
import com.steadygoals.overlay.PopupOverlay;
import com.steadygoals.overlay.ProgressBarsOverlay;
import com.steadygoals.quest.QuestData;
import com.steadygoals.ui.SteadyGoalsPanel;
import com.steadygoals.util.CollectionLogKc;
import com.steadygoals.util.KillCountParser;
import java.awt.image.BufferedImage;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.GameState;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetUtil;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.task.Schedule;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;

/**
 * Steady Goals: splits long goals into a daily chore list.
 * <p>
 * Read-only. It listens to stat, varbit and chat events and never sends input,
 * clicks, menu actions or anything else to the game.
 */
@PluginDescriptor(
	name = "Steady Goals",
	internalName = "steady-goals",
	description = "Split long goals into daily chores with due dates",
	tags = {"goal", "daily", "task", "todo", "tracker", "planner", "kc", "tithe"}
)
public class SteadyGoalsPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private GoalTracker tracker;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private GoalsOverlay goalsOverlay;

	@Inject
	private PopupOverlay popupOverlay;

	@Inject
	private ProgressBarsOverlay progressBars;

	@Inject
	private SteadyGoalsConfig config;

	/**
	 * True on the tick the login refresh ran: its catch-up doesn't pop up progress bars.
	 */
	private boolean justLoggedIn;

	/**
	 * Each skill's XP as last seen (also read from Swing for the form's level quick picks).
	 */
	private final Map<Skill, Integer> lastXp = new ConcurrentHashMap<>();

	@Inject
	private TearsOfGuthix tears;

	/**
	 * Farming patches and bird houses (1.5.1), read only. Made in startUp.
	 */
	private FarmingWorld farmingWorld;
	private FarmingRuns farming;

	private static final String ADD_GOAL_OPTION = "Add a goal to Steady Goals";

	// Tears of Guthix tab contents, rebuilt on the client thread.
	private volatile TogStatus togStatus = new TogStatus();
	private int togTicks;

	private SteadyGoalsPanel panel;
	private NavigationButton navButton;

	// Only touched on the client thread.
	private boolean refreshOnNextTick;
	private boolean freshLogin;
	/**
	 * Quest points changed (a quest was probably finished): re-read quest goals on the next tick.
	 */
	private boolean questsChanged;
	/**
	 * A quest journal opened: read it on the next tick, once its text is filled in (S8, Tears of Guthix).
	 */
	private boolean journalOpened;
	private String lastCollectionPage = "";

	@Provides
	SteadyGoalsConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(SteadyGoalsConfig.class);
	}

	@Override
	protected void startUp()
	{
		farmingWorld = new FarmingWorld();
		farming = new FarmingRuns(farmingWorld);
		panel = injector.getInstance(SteadyGoalsPanel.class);
		panel.setPlugin(this);

		BufferedImage icon = ImageUtil.loadImageResource(getClass(), "icon.png");
		navButton = NavigationButton.builder()
			.tooltip("Steady Goals")
			.icon(icon)
			.priority(7)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);
		overlayManager.add(goalsOverlay);
		overlayManager.add(popupOverlay);
		overlayManager.add(progressBars);

		tracker.load();
		clientThread.invokeLater(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				// Enabled mid-session: varbits are current, so treat it like a fresh login.
				refreshOnNextTick = true;
				freshLogin = true;
			}
		});
		refreshPanel();
	}

	@Override
	protected void shutDown()
	{
		farming = null;
		farmingWorld = null;
		overlayManager.remove(goalsOverlay);
		overlayManager.remove(popupOverlay);
		overlayManager.remove(progressBars);
		goalsOverlay.clear();
		popupOverlay.clear();
		progressBars.clear();
		lastXp.clear();
		tracker.unload();
		clientToolbar.removeNavigation(navButton);
		navButton = null;
		panel = null;
		refreshOnNextTick = false;
		freshLogin = false;
	}

	// ---------------------------------------------------------------- events

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		// Switching accounts: save the old account's goals, load the new one's.
		tears.reset();
		resetFarming();
		tracker.unload();
		tracker.load();
		refreshOnNextTick = true;
		refreshPanel();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.LOGGED_IN)
		{
			refreshOnNextTick = true;
			freshLogin = true;
		}
		else if (state == GameState.LOGIN_SCREEN)
		{
			tracker.save();
			tracker.flushToDisk();
		}
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING || state == GameState.CONNECTION_LOST)
		{
			tears.reset();
			resetFarming();
			lastXp.clear();
			progressBars.clear();
			popupOverlay.clear();
			goalsOverlay.clear();
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (refreshOnNextTick)
		{
			refreshOnNextTick = false;
			justLoggedIn = true;
			tracker.refreshFromClient(freshLogin);
			tracker.sendReminders();
			freshLogin = false;
			togTicks = 0;
			// Read quest and diary states on the next tick (also fills the "finished" list for the add form).
			questsChanged = true;
		}
		else if (questsChanged)
		{
			questsChanged = false;
			tracker.refreshQuests();
		}
		readCollectionLog();
		readFarming();
		for (PopupOverlay.Popup popup : tracker.takePopups())
		{
			popupOverlay.show(popup);
		}
		// Progress bars (1.4.3) for goals that went up while playing; the login catch-up doesn't count.
		List<String> progressed = tracker.takeProgressed();
		if (!progressed.isEmpty() && !justLoggedIn && config.xpDropBar())
		{
			progressBars.onProgress(progressed, tracker.snapshot());
		}
		justLoggedIn = false;
		boolean visited = tears.onGameTick();
		if (journalOpened)
		{
			journalOpened = false;
			visited |= tears.readJournal(questJournalText());
		}
		// The Tears of Guthix tab follows your XP, so rebuild it now and then (every 10 ticks, about 6 seconds).
		if (visited || togTicks-- <= 0)
		{
			togTicks = 10;
			TogStatus status = tears.status();
			boolean changed = visited || !status.sameAs(togStatus);
			togStatus = status;
			if (changed)
			{
				tracker.markUiDirty();
			}
		}
		if (tracker.consumeUiDirty())
		{
			refreshPanel();
		}
	}

	private void resetFarming()
	{
		FarmingRuns f = farming;
		if (f != null)
		{
			f.reset();
		}
	}

	/**
	 * Farming runs (1.5.1): look at the patches around the player and the bird houses once a tick.
	 */
	private void readFarming()
	{
		FarmingRuns f = farming;
		Player player = client.getLocalPlayer();
		if (f == null || player == null || client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		long now = System.currentTimeMillis();
		List<FarmingRuns.Event> events = new ArrayList<>(
			f.observe(farmingWorld.getRegionsForLocation(player.getWorldLocation()), client::getVarbitValue, now));
		events.addAll(f.observeBirdHouses(client::getVarpValue, now));
		for (FarmingRuns.Event e : events)
		{
			if (e.type != null)
			{
				tracker.onPatchPlanted(e.type, e.key, e.inGuild, e.readyAt);
			}
			if (e.contractCheck)
			{
				tracker.onContractCheck(e.contractReadyAt, e.growMillis);
			}
		}
	}

	/**
	 * Farming contract (1.5.1): inspecting or checking the health of a plant in the Farming Guild while a
	 * contract is running counts as a check. Only reads the click; never changes it.
	 */
	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		String option = event.getMenuOption();
		if (option == null || !("Inspect".equalsIgnoreCase(option) || "Check-health".equalsIgnoreCase(option)))
		{
			return;
		}
		Player player = client.getLocalPlayer();
		FarmingWorld world = farmingWorld;
		if (player == null || world == null || client.getVarbitValue(VarbitID.FARMGUILD_CONTRACT_TYPE) == 0)
		{
			return;
		}
		for (FarmingRegion region : world.getRegionsForLocation(player.getWorldLocation()))
		{
			if (region == world.getFarmingGuildRegion())
			{
				tracker.onContractCheck(0, 0);
				return;
			}
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		tracker.onSkillXp(event.getSkill(), event.getXp());
		lastXp.put(event.getSkill(), event.getXp());
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		int varbitId = event.getVarbitId();
		if (varbitId != -1)
		{
			if (tracker.watchesVarbit(varbitId))
			{
				tracker.onVarbitChanged(varbitId, event.getValue());
			}
		}
		else
		{
			if (event.getVarpId() == VarPlayerID.QP)
			{
				questsChanged = true;
			}
			if (event.getVarpId() == VarPlayerID.DOM_LEVEL_HIGHSCORES && event.getValue() > 0)
			{
				// Doom of Mokhaiotl sends no kill count message; RuneLite's Chat Commands plugin reads its KC
				// from this game value, so we do too (S56b).
				tracker.onKnownKc("Doom of Mokhaiotl", event.getValue());
			}
			if (tracker.watchesVarp(event.getVarpId()))
			{
				tracker.onVarpChanged(event.getVarpId(), event.getValue());
			}
		}
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (event.getGroupId() == InterfaceID.QUESTJOURNAL)
		{
			journalOpened = true;
		}
	}

	/**
	 * When a collection log page is open, use the KC it shows for matching boss goals (S33).
	 */
	private void readCollectionLog()
	{
		Widget header = client.getWidget(InterfaceID.Collection.HEADER);
		if (header == null || header.isHidden())
		{
			lastCollectionPage = "";
			return;
		}
		List<String> lines = new ArrayList<>();
		addLines(lines, header, 0);
		if (lines.size() < 2)
		{
			return;
		}
		String title = CollectionLogKc.title(lines.get(0));
		Integer kc = CollectionLogKc.kc(lines.subList(1, lines.size()));
		String page = title + "|" + kc;
		if (kc == null || title.isEmpty() || page.equals(lastCollectionPage))
		{
			return;
		}
		lastCollectionPage = page;
		tracker.onCollectionLogKc(title, kc);
	}

	private static void addLines(List<String> lines, Widget widget, int depth)
	{
		if (widget == null || depth > 2)
		{
			return;
		}
		if (widget.getText() != null && !widget.getText().isEmpty())
		{
			lines.add(widget.getText());
		}
		for (Widget[] children : new Widget[][]{widget.getStaticChildren(), widget.getDynamicChildren()})
		{
			if (children != null)
			{
				for (Widget c : children)
				{
					addLines(lines, c, depth + 1);
				}
			}
		}
	}

	/**
	 * Every line of the open quest journal, joined.
	 */
	private String questJournalText()
	{
		StringBuilder text = new StringBuilder();
		for (int child = 0; child < 64; child++)
		{
			addText(text, client.getWidget(InterfaceID.QUESTJOURNAL, child), 0);
		}
		return text.toString();
	}

	private static void addText(StringBuilder text, Widget widget, int depth)
	{
		if (widget == null || depth > 3)
		{
			return;
		}
		if (widget.getText() != null && !widget.getText().isEmpty())
		{
			text.append(widget.getText()).append(' ');
		}
		for (Widget[] children : new Widget[][]{widget.getDynamicChildren(), widget.getNestedChildren()})
		{
			if (children != null)
			{
				for (Widget c : children)
				{
					addText(text, c, depth + 1);
				}
			}
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		ChatMessageType type = event.getType();
		if (type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.SPAM)
		{
			return;
		}
		KillCountParser.Result kc = KillCountParser.parse(event.getMessage());
		if (kc != null)
		{
			tracker.onKillCount(kc.boss, kc.kc);
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (SteadyGoalsConfig.GROUP.equals(event.getGroup()) && event.getProfile() == null)
		{
			tracker.markUiDirty();
			refreshPanel();
		}
		else if (GoalTracker.CHAT_COMMANDS_KC_GROUP.equals(event.getGroup())
			&& event.getProfile() != null && event.getProfile().equals(tracker.profileKey())
			&& event.getNewValue() != null)
		{
			// Chat Commands learned a KC (kill message, boss kill log or !kc): pass it on.
			try
			{
				int kc = Integer.parseInt(event.getNewValue());
				String boss = event.getKey();
				clientThread.invokeLater(() -> tracker.onRememberedKc(boss, kc));
			}
			catch (NumberFormatException ignored)
			{
				// not a number: not a KC entry
			}
		}
	}

	/**
	 * Once a minute: roll goals over at their reset time and save any progress.
	 * Saving here (not on every XP drop) keeps config writes cheap.
	 */
	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		int iface = WidgetUtil.componentToInterface(event.getActionParam1());
		if (iface == InterfaceID.QUESTLIST && "Read journal:".equals(event.getOption()))
		{
			// Quest list: "Read journal: <quest>" gets an extra "Add a goal to Steady Goals" option.
			QuestData.Entry quest = QuestData.byName(Text.removeTags(event.getTarget()));
			if (quest != null)
			{
				client.createMenuEntry(-1)
					.setOption(ADD_GOAL_OPTION)
					.setTarget(event.getTarget())
					.setType(MenuAction.RUNELITE)
					.onClick(e -> openAddQuestGoal(quest));
			}
			return;
		}
		if (iface == InterfaceID.AREA_TASK)
		{
			// Achievement Diaries list (S17): the game's option is "Open <region> Journal". Add one
			// "Add a goal to Steady Goals" per tier not finished yet, Easy at the top (like Quest Helper's options).
			String option = Text.removeTags(event.getOption());
			if (!option.startsWith("Open ") || hasAddGoalEntry())
			{
				return;
			}
			String region = option.substring("Open ".length()).replace("Journal", "").trim();
			List<QuestData.Entry> tiers = QuestData.unfinishedDiaryTiers(region, finishedQuestKeys());
			for (int i = tiers.size() - 1; i >= 0; i--)
			{
				QuestData.Entry tier = tiers.get(i);
				client.createMenuEntry(-1)
					.setOption(ADD_GOAL_OPTION)
					.setTarget("<col=ff9040>" + tier.name + "</col>")
					.setType(MenuAction.RUNELITE)
					.onClick(e -> openAddQuestGoal(tier));
			}
			return;
		}
		// Skills tab: "View <col=ff981f>Attack</col> guide" gets an extra "Add a goal to Steady Goals" option.
		if (iface != InterfaceID.STATS || !event.getOption().startsWith("View"))
		{
			return;
		}
		String[] words = event.getOption().split(" ");
		if (words.length < 2)
		{
			return;
		}
		Skill skill;
		try
		{
			skill = Skill.valueOf(Text.removeTags(words[1]).toUpperCase());
		}
		catch (IllegalArgumentException e)
		{
			return;
		}
		client.createMenuEntry(-1)
			.setOption(ADD_GOAL_OPTION)
			.setTarget(words[1])
			.setType(MenuAction.RUNELITE)
			.onClick(e -> openAddGoal(skill));
	}

	private void openAddGoal(Skill skill)
	{
		SteadyGoalsPanel p = panel;
		NavigationButton button = navButton;
		if (p == null || button == null)
		{
			return;
		}
		SwingUtilities.invokeLater(() ->
		{
			clientToolbar.openPanel(button);
			p.addGoalFor(skill);
		});
	}

	private boolean hasAddGoalEntry()
	{
		for (MenuEntry entry : client.getMenuEntries())
		{
			if (ADD_GOAL_OPTION.equals(entry.getOption()))
			{
				return true;
			}
		}
		return false;
	}

	private void openAddQuestGoal(QuestData.Entry quest)
	{
		SteadyGoalsPanel p = panel;
		NavigationButton button = navButton;
		if (p == null || button == null)
		{
			return;
		}
		SwingUtilities.invokeLater(() ->
		{
			clientToolbar.openPanel(button);
			p.addGoalForQuest(quest);
		});
	}

	/**
	 * Quests, miniquests and diary tiers already finished on this account, hidden from the add-goal lists.
	 */
	/**
	 * Notes tab (S31): the account they belong to, its text, and saving. Safe from the Swing thread.
	 */
	public String notesAccount()
	{
		return tracker.notesAccount();
	}

	public String notes()
	{
		return tracker.notes();
	}

	public void saveNotes(String account, String text)
	{
		tracker.setNotes(account, text);
	}

	/**
	 * A skill's real level as last seen, or 0 if not known yet (form quick picks, 1.4.2).
	 */
	public int realLevel(Skill skill)
	{
		Integer xp = skill == null ? null : lastXp.get(skill);
		return xp == null ? 0 : Experience.getLevelForXp(xp);
	}

	public Set<String> finishedQuestKeys()
	{
		GoalTracker t = tracker;
		return t == null ? Collections.emptySet() : t.finishedQuestKeys();
	}

	@Schedule(period = 1, unit = ChronoUnit.MINUTES)
	public void minuteTick()
	{
		clientThread.invokeLater(() ->
		{
			tracker.rolloverAll();
			tracker.checkKingdom();
			tracker.checkRuns();
			tracker.refreshQuests();
			tracker.sendReminders();
			tracker.save();
			if (tracker.consumeUiDirty())
			{
				refreshPanel();
			}
		});
	}

	// ---------------------------------------------------------------- panel actions (called from Swing)

	/**
	 * Run an edit on the client thread (unless the data is read-only), then refresh the panel.
	 */
	public void edit(Consumer<GoalTracker> action)
	{
		clientThread.invokeLater(() ->
		{
			if (!tracker.isReadOnly())
			{
				action.accept(tracker);
				// New or changed quest, diary and combat goals get their state (and combat hint) on the next tick.
				questsChanged = true;
			}
			refreshPanel();
		});
	}

	public void addGoal(GoalDraft draft)
	{
		edit(t -> t.add(draft));
	}

	public void updateGoal(String id, GoalDraft draft)
	{
		edit(t -> t.update(id, draft));
	}

	public void setManualValue(String id, long value)
	{
		edit(t -> t.setManualValue(id, value));
	}

	public void removeGoal(String id)
	{
		edit(t -> t.remove(id));
	}

	public void setOverlay(String id, Boolean show, boolean keepDone)
	{
		edit(t -> t.setOverlay(id, show, keepDone));
	}

	public void setFavorite(String id, boolean favorite)
	{
		edit(t -> t.setFavorite(id, favorite));
	}

	public void setDoneToday(String id, boolean done)
	{
		edit(t -> t.setDoneToday(id, done));
	}

	public void archiveGoal(String id)
	{
		edit(t -> t.archive(id));
	}

	public void restoreGoal(String id)
	{
		edit(t ->
		{
			t.restore(id);
			t.refreshFromClient(false);
		});
	}

	public void setComplete(String id, boolean complete)
	{
		edit(t -> t.setComplete(id, complete));
	}

	public void rebuildGoal(String id, long newEnd)
	{
		edit(t -> t.rebuild(id, newEnd));
	}

	public void markMissed(String id)
	{
		edit(t -> t.markMissed(id));
	}

	public void addGroup(GoalGroup group)
	{
		edit(t -> t.addGroup(group));
	}

	public void renameGroup(String id, String name)
	{
		edit(t -> t.renameGroup(id, name));
	}

	public void deleteGroup(String id)
	{
		edit(t -> t.deleteGroup(id));
	}

	public void setTogSkill(String skill)
	{
		clientThread.invokeLater(() ->
		{
			tears.setSkill(skill);
			togStatus = tears.status();
			refreshPanel();
		});
	}

	public void setTogLastVisit(long epochDay)
	{
		clientThread.invokeLater(() ->
		{
			tears.setLastVisit(epochDay);
			togStatus = tears.status();
			refreshPanel();
		});
	}

	/**
	 * The KC RuneLite already remembers for a boss, for pre-filling "Set current KC". May be null.
	 */
	public Integer rememberedKc(String boss)
	{
		return tracker.rememberedKc(boss);
	}

	/**
	 * Save the hand-arranged order of tasks (drag and drop, Move to top / bottom).
	 */
	public void setOrder(List<String> ids)
	{
		edit(t -> t.setOrder(ids));
	}

	private void refreshPanel()
	{
		SteadyGoalsPanel p = panel;
		if (p == null)
		{
			return;
		}
		boolean loaded = tracker.isLoaded();
		List<Goal> goals = tracker.snapshot();
		List<String> order = tracker.getOrder();
		if (loaded && client.getGameState() == GameState.LOGGED_IN)
		{
			goalsOverlay.update(goals, order);
		}
		else
		{
			goalsOverlay.clear();
		}
		List<GoalGroup> groups = tracker.getGroups();
		DataStatus status = tracker.dataStatus();
		TogStatus tog = togStatus;
		int generation = tracker.generation();
		SwingUtilities.invokeLater(() -> p.rebuild(loaded, generation, goals, order, groups, status, tog));
	}

	// ---------------------------------------------------------------- data safety (called from Swing)

	/**
	 * Text to write to an export file.
	 */
	public String exportJson()
	{
		return tracker.exportJson();
	}

	/**
	 * Read an import file. Throws IllegalArgumentException with a message for the player.
	 */
	public SaveCodec.SaveData parseImport(String text)
	{
		return tracker.parseImport(text);
	}

	public boolean hasGoals()
	{
		return !tracker.snapshot().isEmpty();
	}

	/**
	 * Replace or add goals from a file. {@code done} gets the number of goals added, on the Swing thread.
	 */
	public void importData(SaveCodec.SaveData data, boolean replace, Consumer<Integer> done)
	{
		clientThread.invokeLater(() ->
		{
			int added = tracker.importData(data, replace);
			tracker.refreshFromClient(false);
			refreshPanel();
			SwingUtilities.invokeLater(() -> done.accept(added));
		});
	}

	public List<GoalStore.BackupInfo> listBackups()
	{
		return tracker.listBackups();
	}

	/**
	 * Restore a backup. {@code done} gets null on success or a message for the player, on the Swing thread.
	 */
	public void restoreBackup(String key, Consumer<String> done)
	{
		clientThread.invokeLater(() ->
		{
			String error = null;
			try
			{
				tracker.restoreBackup(key);
				tracker.refreshFromClient(false);
			}
			catch (IllegalArgumentException e)
			{
				error = e.getMessage();
			}
			refreshPanel();
			String message = error;
			SwingUtilities.invokeLater(() -> done.accept(message));
		});
	}

	public void startFresh()
	{
		clientThread.invokeLater(() ->
		{
			tracker.startFresh();
			refreshPanel();
		});
	}

	public void dismissDataWarning()
	{
		tracker.dismissWarning();
		refreshPanel();
	}
}
