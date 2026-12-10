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

import com.steadygoals.data.DataStatus;
import com.steadygoals.data.GoalStore;
import com.steadygoals.data.SaveCodec;
import com.steadygoals.model.Goal;
import com.steadygoals.model.GoalDraft;
import com.steadygoals.model.GoalGroup;
import com.steadygoals.model.TogStatus;
import com.steadygoals.ui.SteadyGoalsPanel;
import com.steadygoals.util.KillCountParser;
import com.google.inject.Provides;
import java.awt.image.BufferedImage;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.MenuAction;
import net.runelite.api.Skill;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.VarbitChanged;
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
	private TearsOfGuthix tears;

	/**
	 * The Skills tab (interface 320), for the "Add a goal to Steady Goals" right-click option.
	 */
	private static final int SKILLS_INTERFACE = 320;
	private static final String ADD_GOAL_OPTION = "Add a goal to Steady Goals";

	// Tears of Guthix tab contents, rebuilt on the client thread.
	private volatile TogStatus togStatus = new TogStatus();
	private int togTicks;

	private SteadyGoalsPanel panel;
	private NavigationButton navButton;

	// Only touched on the client thread.
	private boolean refreshOnNextTick;
	private boolean freshLogin;

	@Provides
	SteadyGoalsConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(SteadyGoalsConfig.class);
	}

	@Override
	protected void startUp()
	{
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
		}
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING || state == GameState.CONNECTION_LOST)
		{
			tears.reset();
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (refreshOnNextTick)
		{
			refreshOnNextTick = false;
			tracker.refreshFromClient(freshLogin);
			tracker.sendReminders();
			freshLogin = false;
			togTicks = 0;
		}
		boolean visited = tears.onGameTick();
		// The Tears of Guthix tab follows your XP, so rebuild it now and then (every 10 ticks, about 6 seconds).
		if (visited || togTicks-- <= 0)
		{
			togTicks = 10;
			TogStatus status = tears.status();
			boolean changed = visited || !sameTog(status, togStatus);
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

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		tracker.onSkillXp(event.getSkill(), event.getXp());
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
		else if (tracker.watchesVarp(event.getVarpId()))
		{
			tracker.onVarpChanged(event.getVarpId(), event.getValue());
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
		// Skills tab: "View <col=ff981f>Attack</col> guide" gets an extra "Add a goal to Steady Goals" option.
		if (WidgetUtil.componentToInterface(event.getActionParam1()) != SKILLS_INTERFACE
			|| !event.getOption().startsWith("View"))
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

	@Schedule(period = 1, unit = ChronoUnit.MINUTES)
	public void minuteTick()
	{
		clientThread.invokeLater(() ->
		{
			tracker.rolloverAll();
			tracker.sendReminders();
			tracker.save();
			if (tracker.consumeUiDirty())
			{
				refreshPanel();
			}
		});
	}

	// ---------------------------------------------------------------- panel actions (called from Swing)

	public void addGoal(GoalDraft draft)
	{
		clientThread.invokeLater(() ->
		{
			if (!tracker.isReadOnly())
			{
				tracker.add(draft);
			}
			refreshPanel();
		});
	}

	public void updateGoal(String id, GoalDraft draft)
	{
		clientThread.invokeLater(() ->
		{
			if (!tracker.isReadOnly())
			{
				tracker.update(id, draft);
			}
			refreshPanel();
		});
	}

	public void setManualValue(String id, long value)
	{
		clientThread.invokeLater(() ->
		{
			if (!tracker.isReadOnly())
			{
				tracker.setManualValue(id, value);
			}
			refreshPanel();
		});
	}

	public void removeGoal(String id)
	{
		clientThread.invokeLater(() ->
		{
			if (!tracker.isReadOnly())
			{
				tracker.remove(id);
			}
			refreshPanel();
		});
	}

	public void setFavorite(String id, boolean favorite)
	{
		clientThread.invokeLater(() ->
		{
			if (!tracker.isReadOnly())
			{
				tracker.setFavorite(id, favorite);
			}
			refreshPanel();
		});
	}

	public void setDoneToday(String id, boolean done)
	{
		clientThread.invokeLater(() ->
		{
			if (!tracker.isReadOnly())
			{
				tracker.setDoneToday(id, done);
			}
			refreshPanel();
		});
	}

	public void archiveGoal(String id)
	{
		clientThread.invokeLater(() ->
		{
			if (!tracker.isReadOnly())
			{
				tracker.archive(id);
			}
			refreshPanel();
		});
	}

	public void restoreGoal(String id)
	{
		clientThread.invokeLater(() ->
		{
			if (!tracker.isReadOnly())
			{
				tracker.restore(id);
				tracker.refreshFromClient(false);
			}
			refreshPanel();
		});
	}

	/**
	 * Clear today's arrow moves (used when the sort order is changed).
	 */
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
			}
			refreshPanel();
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

	private static boolean sameTog(TogStatus a, TogStatus b)
	{
		if (a.loggedIn != b.loggedIn || a.lastVisit != b.lastVisit || a.xpSince != b.xpSince || a.qpSince != b.qpSince
			|| a.gaps.size() != b.gaps.size() || !java.util.Objects.equals(a.skill, b.skill))
		{
			return false;
		}
		for (int i = 0; i < a.gaps.size(); i++)
		{
			if (a.gaps.get(i).xp != b.gaps.get(i).xp || !a.gaps.get(i).skill.equals(b.gaps.get(i).skill))
			{
				return false;
			}
		}
		return true;
	}

	/**
	 * The KC RuneLite already remembers for a boss, for pre-filling "Set current KC". May be null.
	 */
	public Integer rememberedKc(String boss)
	{
		return tracker.rememberedKc(boss);
	}

	/**
	 * Save today's manual order after an up/down arrow click. Resets at local midnight.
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
		List<GoalGroup> groups = tracker.getGroups();
		DataStatus status = tracker.dataStatus();
		TogStatus tog = togStatus;
		SwingUtilities.invokeLater(() -> p.rebuild(loaded, goals, order, groups, status, tog));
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
