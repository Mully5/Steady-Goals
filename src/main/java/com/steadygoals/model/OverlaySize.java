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
 * How big the overlay's boxes (1.4.2) and the pop-up (1.4.3) are. Large is the 1.4.2 size; the others step down.
 */
public enum OverlaySize
{
	LARGE("Large", 24, 20, 4, 1.0),
	MEDIUM("Medium", 20, 16, 3, 0.82),
	SMALL("Small", 16, 13, 3, 0.66);

	private final String label;
	public final int box;
	public final int icon;
	public final int bar;
	/**
	 * The pop-up's scale.
	 */
	public final double scale;

	OverlaySize(String label, int box, int icon, int bar, double scale)
	{
		this.scale = scale;
		this.label = label;
		this.box = box;
		this.icon = icon;
		this.bar = bar;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
