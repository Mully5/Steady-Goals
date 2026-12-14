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
package com.steadygoals.quest;

import net.runelite.api.Client;
import net.runelite.api.ScriptID;

/**
 * Reads quest and diary progress from the game. Call on the client thread, outside other scripts
 * (e.g. on a game tick), because it runs the game's quest status script.
 */
public final class QuestStates
{
	public static final int NOT_STARTED = 0;
	public static final int STARTED = 1;
	public static final int FINISHED = 2;

	private QuestStates()
	{
	}

	/**
	 * {@link #NOT_STARTED}, {@link #STARTED} or {@link #FINISHED}.
	 */
	public static int read(Client client, QuestData.Entry e)
	{
		if (e.questId >= 0)
		{
			// The same script RuneLite's Quest#getState runs: 1 = not started, 2 = finished, anything else = started.
			client.runScript(ScriptID.QUEST_STATUS_GET, e.questId);
			int status = client.getIntStack()[0];
			return status == 2 ? FINISHED : status == 1 ? NOT_STARTED : STARTED;
		}
		if (e.varbit >= 0)
		{
			return fromVarbit(e, client.getVarbitValue(e.varbit));
		}
		return NOT_STARTED;
	}

	/**
	 * Progress from the entry's varbit value (diaries, and quests without a quest id).
	 */
	public static int fromVarbit(QuestData.Entry e, int value)
	{
		return value >= e.varbitValue ? FINISHED : value > 0 ? STARTED : NOT_STARTED;
	}
}
