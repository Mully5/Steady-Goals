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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;

public class CelebrationsTest
{
	private static Set<String> set(String... ids)
	{
		return new HashSet<>(Arrays.asList(ids));
	}

	@Test
	public void alreadyDoneAtLoadNeverCelebrates()
	{
		Celebrations c = new Celebrations();
		assertFalse(c.update(set("a"), true, 0));
		assertFalse(c.update(set("a"), true, 10));
		assertEquals(0, c.startOf("a"));
		assertTrue(c.heldBack().isEmpty());
	}

	@Test
	public void heldBackUntilItCanCelebrateThenShown()
	{
		Celebrations c = new Celebrations();
		c.update(Collections.emptySet(), true, 0);
		// Done while the panel is closed: held in place, no celebration yet.
		assertFalse(c.update(set("a"), false, 100));
		assertEquals(set("a"), c.heldBack());
		// Panel opened: it celebrates.
		assertTrue(c.update(set("a"), true, 200));
		assertEquals(200, c.startOf("a"));
		assertFalse(c.finishExpired(1000, 1400));
		assertTrue(c.finishExpired(1700, 1400));
		assertTrue(c.running().isEmpty());
		assertTrue(c.heldBack().isEmpty());
		// Shown now, so it doesn't celebrate again.
		assertFalse(c.update(set("a"), true, 2000));
	}

	@Test
	public void undoneTaskIsForgotten()
	{
		Celebrations c = new Celebrations();
		c.update(Collections.emptySet(), true, 0);
		c.update(set("a"), true, 100);
		c.update(Collections.emptySet(), true, 200);
		assertEquals(0, c.startOf("a"));
		assertTrue(c.heldBack().isEmpty());
	}
}
