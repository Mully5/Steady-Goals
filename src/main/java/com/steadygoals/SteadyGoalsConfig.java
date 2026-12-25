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

import com.steadygoals.model.OverlayContent;
import com.steadygoals.model.OverlaySize;
import com.steadygoals.model.PopupMode;
import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(SteadyGoalsConfig.GROUP)
public interface SteadyGoalsConfig extends Config
{
	String GROUP = "steadygoals";

	@ConfigSection(
		name = "Display",
		description = "How goals are shown in the side panel",
		position = 0
	)
	String displaySection = "display";

	@ConfigSection(
		name = "Colors",
		description = "Card colors by category and schedule",
		position = 1
	)
	String coloursSection = "colours";

	@ConfigSection(
		name = "Notifications",
		description = "Chat messages when goals progress",
		position = 2
	)
	String notificationsSection = "notifications";

	@ConfigSection(
		name = "Overlay and pop-ups",
		description = "The in-game overlay, pop-ups and the bar under the XP drops",
		position = 3
	)
	String overlaySection = "overlay";

	@ConfigItem(
		keyName = "overlayContent",
		name = "Overlay shows",
		description = "Which goals get a small box on the in-game overlay. A card's own 'Show on overlay' choice wins.",
		section = overlaySection,
		position = 0
	)
	default OverlayContent overlayContent()
	{
		return OverlayContent.DAILIES_AND_FAVORITES;
	}

	@ConfigItem(
		keyName = "overlaySize",
		name = "Overlay box size",
		description = "How big the overlay's boxes are",
		section = overlaySection,
		position = 1
	)
	default OverlaySize overlaySize()
	{
		return OverlaySize.LARGE;
	}

	@ConfigItem(
		keyName = "popups",
		name = "Pop-ups",
		description = "A small ring that slides out from the left edge when a goal is done for today or complete",
		section = overlaySection,
		position = 2
	)
	default PopupMode popups()
	{
		return PopupMode.BOTH;
	}

	@ConfigItem(
		keyName = "popupSize",
		name = "Pop-up size",
		description = "How big the pop-up is",
		section = overlaySection,
		position = 3
	)
	default OverlaySize popupSize()
	{
		return OverlaySize.LARGE;
	}

	@Range(min = 2, max = 10)
	@Units(Units.SECONDS)
	@ConfigItem(
		keyName = "popupSeconds",
		name = "Pop-up time",
		description = "How long each pop-up stays on screen",
		section = overlaySection,
		position = 4
	)
	default int popupSeconds()
	{
		return 4;
	}

	@ConfigItem(
		keyName = "xpDropBar",
		name = "Progress bars",
		description = "When a goal goes up (XP, KC, points...), briefly show its bar for today under the XP drops",
		section = overlaySection,
		position = 5
	)
	default boolean xpDropBar()
	{
		return true;
	}

	@ConfigItem(
		keyName = "runReadyPopup",
		name = "Run ready pop-ups",
		description = "A pop-up (and a box on the overlay) when a farming or bird house run is ready to do again",
		section = overlaySection,
		position = 6
	)
	default boolean runReadyPopup()
	{
		return true;
	}

	@ConfigItem(
		keyName = "compactNumbers",
		name = "Short numbers",
		description = "Show amounts like 100k and 1.23M instead of 100,000 and 1,230,000",
		section = displaySection,
		position = 0
	)
	default boolean compactNumbers()
	{
		return true;
	}

	@ConfigItem(
		keyName = "useChatCommandsKc",
		name = "Use remembered KC",
		description = "Use the KC RuneLite's Chat Commands plugin remembers (from kill messages, the boss kill log and !kc)",
		section = displaySection,
		position = 2
	)
	default boolean useChatCommandsKc()
	{
		return true;
	}

	@ConfigItem(
		keyName = "dailyColour",
		name = "Daily tasks",
		description = "Outline and bar color for tasks that repeat every day",
		section = coloursSection,
		position = 0
	)
	default Color dailyColour()
	{
		return new Color(200, 200, 200);
	}

	@ConfigItem(
		keyName = "customColour",
		name = "Custom goals",
		description = "Outline and bar color for one-time goals you set yourself (XP, levels, KC, points...)",
		section = coloursSection,
		position = 1
	)
	default Color customColour()
	{
		return new Color(196, 164, 120);
	}

	@ConfigItem(
		keyName = "questColour",
		name = "Quests",
		description = "Outline and bar color for quest, miniquest and quest point goals",
		section = coloursSection,
		position = 2
	)
	default Color questColour()
	{
		return new Color(66, 133, 244);
	}

	@ConfigItem(
		keyName = "diaryColour",
		name = "Achievement diaries",
		description = "Outline and bar color for achievement diary goals",
		section = coloursSection,
		position = 3
	)
	default Color diaryColour()
	{
		return new Color(67, 160, 71);
	}

	@ConfigItem(
		keyName = "togColour",
		name = "Tears of Guthix",
		description = "Outline and bar color for tasks made from the ToG tab",
		section = coloursSection,
		position = 4
	)
	default Color togColour()
	{
		return new Color(220, 220, 220);
	}

	@ConfigItem(
		keyName = "behindColour",
		name = "Behind schedule",
		description = "Card shade and (+amount) color when a goal is behind",
		section = coloursSection,
		position = 5
	)
	default Color behindColour()
	{
		return new Color(229, 57, 53);
	}

	@ConfigItem(
		keyName = "aheadColour",
		name = "Ahead of schedule",
		description = "Card shade and (-amount) color when a goal is ahead",
		section = coloursSection,
		position = 6
	)
	default Color aheadColour()
	{
		return new Color(76, 175, 80);
	}

	@ConfigItem(
		keyName = "favouriteColour",
		name = "Favorites",
		description = "Star and title color for favorite tasks",
		section = coloursSection,
		position = 7
	)
	default Color favoriteColour()
	{
		return new Color(212, 175, 55);
	}

	@ConfigItem(
		keyName = "doneColour",
		name = "Done and completed",
		description = "Color for tasks done for today and finished goals",
		section = coloursSection,
		position = 8
	)
	default Color doneColour()
	{
		return new Color(80, 80, 80);
	}

	@ConfigItem(
		keyName = "notifyDoneToday",
		name = "Done for today in Chat Box",
		description = "Chat box message when today's amount for a task is reached",
		section = notificationsSection,
		position = 0
	)
	default boolean notifyDoneToday()
	{
		return true;
	}

	@ConfigItem(
		keyName = "notifyComplete",
		name = "Goal complete in Chat Box",
		description = "Chat box message when a goal with a due date is finished",
		section = notificationsSection,
		position = 1
	)
	default boolean notifyComplete()
	{
		return true;
	}

	@ConfigItem(
		keyName = "notifyDueTomorrow",
		name = "Due tomorrow in Chat Box",
		description = "Chat box message the day before a goal is due, if it isn't finished",
		section = notificationsSection,
		position = 2
	)
	default boolean notifyDueTomorrow()
	{
		return true;
	}

	@ConfigItem(
		keyName = "notifyOverdue",
		name = "Overdue in Chat Box",
		description = "Chat box message when a goal passes its due date unfinished",
		section = notificationsSection,
		position = 3
	)
	default boolean notifyOverdue()
	{
		return true;
	}

	@ConfigItem(
		keyName = "notifyRunReady",
		name = "Run ready in Chat Box",
		description = "Chat box message when a farming or bird house run's crops are grown and it's ready to do again",
		section = notificationsSection,
		position = 4
	)
	default boolean notifyRunReady()
	{
		return true;
	}

	@ConfigItem(
		keyName = "longTermDays",
		name = "Long-term after (days)",
		description = "Goals due more than this many days from today show under the Long-term filter",
		section = displaySection,
		position = 3
	)
	default int longTermDays()
	{
		return 3;
	}

	@ConfigItem(keyName = "homeFilter", name = "", description = "", hidden = true)
	default String homeFilter()
	{
		return "ALL";
	}

	@ConfigItem(keyName = "homeFilter", name = "", description = "", hidden = true)
	void homeFilter(String filter);

	@ConfigItem(keyName = "hideFutureNotice", name = "", description = "", hidden = true)
	default boolean hideFutureNotice()
	{
		return false;
	}

	@ConfigItem(keyName = "hideFutureNotice", name = "", description = "", hidden = true)
	void hideFutureNotice(boolean hide);
}
