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

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Prerequisites between goals: which goals are locked, which completion goals are done, and loop checks.
 */
public final class Links
{
	private Links()
	{
	}

	/**
	 * Work out {@link Goal#locked}, {@link Goal#requirementsDone} and the "x / y done" counts for every goal.
	 * A requirement counts as done when it's complete, archived, or no longer exists.
	 */
	public static void update(List<Goal> goals)
	{
		Map<String, Goal> byId = new HashMap<>();
		for (Goal g : goals)
		{
			byId.put(g.id, g);
		}
		Map<String, Boolean> done = new HashMap<>();
		for (Goal g : goals)
		{
			isDone(g, byId, done, new HashSet<>());
		}
		for (Goal g : goals)
		{
			int total = 0;
			int count = 0;
			for (String id : g.requiredIds())
			{
				Goal r = byId.get(id);
				if (r == null)
				{
					continue;
				}
				total++;
				if (isDone(r, byId, done, new HashSet<>()))
				{
					count++;
				}
			}
			g.requiresCount = total;
			g.requiresDoneCount = count;
			g.requirementsDone = count == total;
			// A completion goal is never "locked": waiting for its requirements is how it works.
			// A quest finished in game is done even if a requirement goal isn't (e.g. a level met with a boost).
			g.locked = !g.archived && total > count && g.source != SourceType.COMPLETION
				&& g.kind == GoalKind.DEADLINE && !g.manualComplete && !g.isComplete();
		}
	}

	private static boolean isDone(Goal g, Map<String, Goal> byId, Map<String, Boolean> done, Set<String> visiting)
	{
		Boolean known = done.get(g.id);
		if (known != null)
		{
			return known;
		}
		if (!visiting.add(g.id))
		{
			// A loop slipped through (e.g. from an imported file): treat it as not done rather than looping forever.
			return false;
		}
		boolean result;
		if (g.archived)
		{
			result = true;
		}
		else if (g.source == SourceType.COMPLETION && g.kind == GoalKind.DEADLINE && !g.manualComplete)
		{
			result = true;
			for (String id : g.requiredIds())
			{
				Goal r = byId.get(id);
				if (r != null && !isDone(r, byId, done, visiting))
				{
					result = false;
				}
			}
			g.requirementsDone = result;
		}
		else
		{
			result = g.isComplete();
		}
		visiting.remove(g.id);
		done.put(g.id, result);
		return result;
	}

	/**
	 * Would making {@code goalId} require {@code required} create a loop (A needs B, B needs A, or longer)?
	 */
	public static boolean wouldLoop(List<Goal> goals, String goalId, List<String> required)
	{
		Map<String, Goal> byId = new HashMap<>();
		for (Goal g : goals)
		{
			byId.put(g.id, g);
		}
		Deque<String> todo = new ArrayDeque<>(required);
		Set<String> seen = new HashSet<>();
		while (!todo.isEmpty())
		{
			String id = todo.pop();
			if (id.equals(goalId))
			{
				return true;
			}
			if (!seen.add(id))
			{
				continue;
			}
			Goal g = byId.get(id);
			if (g != null)
			{
				todo.addAll(g.requiredIds());
			}
		}
		return false;
	}
}
