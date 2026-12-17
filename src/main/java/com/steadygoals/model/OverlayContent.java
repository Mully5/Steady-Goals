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
package com.steadygoals.model;

/**
 * Which goals the in-game overlay shows (v1.4).
 */
public enum OverlayContent
{
	OFF("Off"),
	DAILIES("Dailies"),
	FAVORITES("Favorites"),
	DAILIES_AND_FAVORITES("Dailies & Favorites"),
	DUE_DATES("Goals with due dates");

	private final String label;

	OverlayContent(String label)
	{
		this.label = label;
	}

	@Override
	public String toString()
	{
		return label;
	}

	/**
	 * Whether a goal is on the overlay: its own "Show on overlay" choice wins, then this setting.
	 * Archived, locked and not-yet-started goals never show; a goal done for today or complete hides unless its "Keep on overlay once done" is ticked.
	 */
	public boolean shows(Goal g, DailyPlan plan)
	{
		if (g.archived || plan.isLocked() || plan.isNotStarted())
		{
			return false;
		}
		if (!g.overlayKeepDone && (plan.isDoneToday() || plan.isComplete()))
		{
			return false;
		}
		if (g.overlayShow != null)
		{
			return g.overlayShow;
		}
		switch (this)
		{
			case DAILIES:
				return g.kind == GoalKind.DAILY;
			case FAVORITES:
				return g.favorite;
			case DAILIES_AND_FAVORITES:
				return g.kind == GoalKind.DAILY || g.favorite;
			case DUE_DATES:
				return g.kind == GoalKind.DEADLINE && !g.isUndated() && !plan.isComplete();
			default:
				return false;
		}
	}
}
