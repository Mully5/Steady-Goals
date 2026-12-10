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
package com.steadygoals.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Which tasks celebrate, and when. A task that becomes done is held in place until it can celebrate (the panel is
 * open on Home or Groups); after its celebration it counts as shown and moves to "Completed today".
 * Tasks already done when an account loads never celebrate.
 */
final class Celebrations
{
	private final Set<String> shownDone = new HashSet<>();
	private final Set<String> holdBack = new HashSet<>();
	private final Map<String, Long> started = new HashMap<>();
	private boolean seenFirstLoad;

	/**
	 * Start afresh (new account or logged out).
	 */
	void reset()
	{
		seenFirstLoad = false;
		shownDone.clear();
		holdBack.clear();
		started.clear();
	}

	/**
	 * Take in which tasks are done now.
	 *
	 * @param canCelebrate whether held-back tasks may start celebrating now
	 * @return true if any celebration is running
	 */
	boolean update(Set<String> doneNow, boolean canCelebrate, long now)
	{
		if (!seenFirstLoad)
		{
			seenFirstLoad = true;
			shownDone.clear();
			shownDone.addAll(doneNow);
			return false;
		}
		// Undone (a new day, or Undo): forget them.
		shownDone.retainAll(doneNow);
		holdBack.retainAll(doneNow);
		started.keySet().retainAll(doneNow);
		for (String id : doneNow)
		{
			if (!shownDone.contains(id))
			{
				holdBack.add(id);
			}
		}
		if (!canCelebrate)
		{
			return false;
		}
		for (String id : holdBack)
		{
			started.putIfAbsent(id, now);
		}
		return !started.isEmpty();
	}

	/**
	 * End the celebrations that have run for longer than {@code durationMs}.
	 *
	 * @return true if any ended
	 */
	boolean finishExpired(long now, long durationMs)
	{
		boolean finished = false;
		for (Map.Entry<String, Long> e : new ArrayList<>(started.entrySet()))
		{
			if (now - e.getValue() > durationMs)
			{
				started.remove(e.getKey());
				holdBack.remove(e.getKey());
				shownDone.add(e.getKey());
				finished = true;
			}
		}
		return finished;
	}

	/**
	 * Tasks celebrating right now.
	 */
	Set<String> running()
	{
		return started.keySet();
	}

	/**
	 * When the task's celebration started, or 0 if it isn't celebrating.
	 */
	long startOf(String id)
	{
		Long start = started.get(id);
		return start == null ? 0 : start;
	}

	/**
	 * Done tasks that stay where they were until they've celebrated.
	 */
	Set<String> heldBack()
	{
		return holdBack;
	}
}
