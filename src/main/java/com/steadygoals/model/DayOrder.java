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

import java.util.ArrayList;
import java.util.List;

/**
 * Saved next to the goals: the order of tasks on Home (kept day over day since 1.2) and the custom groups.
 * The name is from 1.1, when the order reset every day; it's kept so older saves still load.
 */
public class DayOrder
{
	public long day;
	public List<String> ids = new ArrayList<>();
	public List<GoalGroup> groups = new ArrayList<>();

	public List<GoalGroup> groupList()
	{
		if (groups == null)
		{
			groups = new ArrayList<>();
		}
		return groups;
	}

	public DayOrder copy()
	{
		DayOrder d = new DayOrder();
		d.day = day;
		d.ids = new ArrayList<>(ids == null ? new ArrayList<>() : ids);
		for (GoalGroup g : groupList())
		{
			d.groups.add(g.copy());
		}
		return d;
	}
}
