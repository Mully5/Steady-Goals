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

import com.steadygoals.GameDaily;
import com.steadygoals.PointSystem;
import com.steadygoals.model.Goal;
import com.steadygoals.model.RunType;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import net.runelite.api.Skill;
import net.runelite.api.gameval.SpriteID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.hiscore.HiscoreSkill;
import net.runelite.client.hiscore.HiscoreSkillType;
import net.runelite.client.util.AsyncBufferedImage;
import net.runelite.client.util.ImageUtil;

/**
 * Icons for goals, all taken from the game or RuneLite: skill icons, the boss icons from the
 * hiscores, and item pictures.
 * <p>
 * An icon is saved on the goal as text: {@code skill:MINING}, {@code boss:VORKATH} (a RuneLite
 * {@link HiscoreSkill} name) or {@code item:1391}. A goal without one shows the default for what it tracks.
 * Only used on the Swing thread; images that load later are filled in when ready.
 */
@Singleton
public class GoalIcons
{
	private static final String WANTED = "steadyGoals.icon";
	/**
	 * Icons are drawn in a square this many pixels wide.
	 */
	static final int SIZE = 26;

	private static final String SKILL = "skill:";
	private static final String BOSS = "boss:";
	static final String ITEM = "item:";
	private static final String SPRITE = "sprite:";

	/**
	 * Game interface icons offered in the icon picker's Icons tab.
	 */
	public enum GameIcon
	{
		QUESTS("Quests", SpriteID.SideIcons.QUEST),
		ACHIEVEMENT_DIARIES("Achievement diaries", SpriteID.SideIcons.ACHIEVEMENT_DIARIES),
		COMBAT("Combat", SpriteID.SideIcons.COMBAT),
		STATS("Stats", SpriteID.SideIcons.STATS),
		INVENTORY("Inventory", SpriteID.SideIcons.INVENTORY),
		EQUIPMENT("Equipment", SpriteID.SideIcons.EQUIPMENT),
		MAGIC("Magic", SpriteID.SideIcons.MAGIC),
		ANCIENT_MAGICKS("Ancient Magicks", SpriteID.SideIcons.SPELLBOOK_ANCIENT_MAGICKS),
		LUNAR("Lunar spells", SpriteID.SideIcons.SPELLBOOK_LUNAR),
		ARCEUUS("Arceuus spells", SpriteID.SideIcons.SPELLBOOK_ARCEUUS),
		MINIGAMES("Minigames", SpriteID.SideIcons.MINIGAMES),
		RAIDING_PARTY("Raiding party", SpriteID.SideIcons.RAIDING_PARTY),
		KOUREND("Kourend", SpriteID.SideIcons.KOUREND),
		HOUSE("House", SpriteID.SideIcons.HOUSE),
		FRIENDS_CHAT("Friends chat", SpriteID.SideIcons.FRIENDS_CHAT),
		EMOTES("Emotes", SpriteID.SideIcons.EMOTES),
		MUSIC("Music", SpriteID.SideIcons.MUSIC),
		OPTIONS("Settings", SpriteID.SideIcons.OPTIONS);

		private final String label;
		private final int spriteId;

		GameIcon(String label, int spriteId)
		{
			this.label = label;
			this.spriteId = spriteId;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	private final SkillIconManager skillIconManager;
	private final SpriteManager spriteManager;
	private final ItemManager itemManager;
	private final BufferedImage fallback;

	/**
	 * Finished (scaled, maybe dimmed) icons by "ref|dim".
	 */
	private final Map<String, ImageIcon> cache = new ConcurrentHashMap<>();

	/**
	 * Images for the in-game overlay and pop-ups, by ref. Filled in as they load.
	 */
	private final Map<String, BufferedImage> images = new ConcurrentHashMap<>();

	@Inject
	GoalIcons(SkillIconManager skillIconManager, SpriteManager spriteManager, ItemManager itemManager)
	{
		this.skillIconManager = skillIconManager;
		this.spriteManager = spriteManager;
		this.itemManager = itemManager;
		this.fallback = ImageUtil.loadImageResource(GoalIcons.class, "/com/steadygoals/icon.png");
	}

	// ---------------------------------------------------------------- which icon

	/**
	 * The icon to show for a goal: the player's choice, or the default.
	 */
	public static String iconFor(Goal g)
	{
		return g.icon != null ? g.icon : defaultFor(g.source == null ? null : g.source.name(), g.sourceKey);
	}

	/**
	 * Default icon for what a goal tracks, or null for the plugin's own icon.
	 *
	 * @param source    a SourceType name
	 * @param sourceKey the skill, boss, daily task or point system
	 */
	public static String defaultFor(String source, String sourceKey)
	{
		if (source == null || sourceKey == null)
		{
			return null;
		}
		switch (source)
		{
			case "SKILL_XP":
			case "SKILL_LEVEL":
				return SKILL + sourceKey;
			case "BOSS_KC":
			{
				HiscoreSkill boss = findBoss(sourceKey);
				return boss == null ? null : BOSS + boss.name();
			}
			case "POINTS":
			{
				PointSystem p = PointSystem.fromName(sourceKey);
				return p == null ? null : p.getIcon();
			}
			case "GAME_DAILY":
			{
				GameDaily d = GameDaily.fromName(sourceKey);
				return d == null ? null : ITEM + d.getIconItemId();
			}
			case "QUEST":
			case "QUEST_POINTS":
				return sprite(GameIcon.QUESTS);
			case "DIARY":
				return sprite(GameIcon.ACHIEVEMENT_DIARIES);
			case "COMBAT_LEVEL":
				return sprite(GameIcon.COMBAT);
			case "FARMING_RUN":
			{
				RunType type = RunType.fromName(sourceKey);
				return type == null ? null : ITEM + type.iconItemId();
			}
			case "FARMING_CONTRACT":
				return ITEM + RunType.CONTRACT_ICON;
			default:
				return null;
		}
	}

	/**
	 * The game's small skill icon (as in the Skills tab), or null if it isn't available.
	 */
	public ImageIcon smallSkill(Skill skill)
	{
		BufferedImage img = skillIconManager.getSkillImage(skill, true);
		return img == null ? null : new ImageIcon(img);
	}

	public static String skill(Skill skill)
	{
		return SKILL + skill.name();
	}

	public static String boss(HiscoreSkill boss)
	{
		return BOSS + boss.name();
	}

	public static String item(int itemId)
	{
		return ITEM + itemId;
	}

	public static String sprite(GameIcon icon)
	{
		return SPRITE + icon.name();
	}

	/**
	 * Every boss RuneLite has a hiscore icon for, A to Z.
	 */
	public static List<HiscoreSkill> bosses()
	{
		List<HiscoreSkill> list = new ArrayList<>();
		for (HiscoreSkill s : HiscoreSkill.values())
		{
			if (s.getType() == HiscoreSkillType.BOSS)
			{
				list.add(s);
			}
		}
		list.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
		return Collections.unmodifiableList(list);
	}

	/**
	 * Match a boss name from a KC message ("Barrows", "Corrupted Gauntlet") to its hiscore entry
	 * ("Barrows Chests", "The Corrupted Gauntlet").
	 */
	static HiscoreSkill findBoss(String name)
	{
		String key = normalise(name);
		if (key.isEmpty())
		{
			return null;
		}
		// S56d: bosses with no hiscore icon of their own borrow the closest one.
		key = ICON_ALIASES.getOrDefault(key, key);
		if (key.startsWith("the") && findExact(key) == null)
		{
			// "The Mimic" is "Mimic" on the hiscores.
			HiscoreSkill plain = findExact(key.substring(3));
			if (plain != null)
			{
				return plain;
			}
		}
		HiscoreSkill startsWith = null;
		for (HiscoreSkill s : HiscoreSkill.values())
		{
			if (s.getType() != HiscoreSkillType.BOSS)
			{
				continue;
			}
			String n = normalise(s.getName());
			if (n.equals(key) || n.equals("the" + key))
			{
				return s;
			}
			if (startsWith == null && n.startsWith(key))
			{
				startsWith = s;
			}
		}
		return startsWith;
	}

	private static final Map<String, String> ICON_ALIASES = Map.of(
		"theatreofbloodentrymode", "theatreofblood",
		"tombsofamascutentrymode", "tombsofamascut",
		"fortiscolosseum", "solheredit");

	private static HiscoreSkill findExact(String key)
	{
		for (HiscoreSkill s : HiscoreSkill.values())
		{
			if (s.getType() == HiscoreSkillType.BOSS && normalise(s.getName()).equals(key))
			{
				return s;
			}
		}
		return null;
	}

	private static String normalise(String name)
	{
		return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
	}

	// ---------------------------------------------------------------- drawing

	/**
	 * Put an icon on a label. {@code dim} greys it out (for finished tasks).
	 */
	public void apply(JLabel label, String ref, boolean dim)
	{
		String key = ref + "|" + dim;
		// Remember what this label should show now, so a slow image that arrives later for an
		// older choice (e.g. the first boss in a list) can't replace it.
		label.putClientProperty(WANTED, key);
		ImageIcon cached = cache.get(key);
		if (cached != null)
		{
			label.setIcon(cached);
			return;
		}
		label.setIcon(finish(fallback, dim, null));
		if (ref == null)
		{
			return;
		}
		try
		{
			if (ref.startsWith(SKILL))
			{
				Skill skill = Skill.valueOf(ref.substring(SKILL.length()));
				label.setIcon(finish(skillIconManager.getSkillImage(skill, false), dim, key));
			}
			else if (ref.startsWith(BOSS))
			{
				HiscoreSkill boss = HiscoreSkill.valueOf(ref.substring(BOSS.length()));
				spriteManager.getSpriteAsync(boss.getSpriteId(), 0, img ->
					SwingUtilities.invokeLater(() -> setIfWanted(label, key, finish(img, dim, key))));
			}
			else if (ref.startsWith(SPRITE))
			{
				GameIcon icon = GameIcon.valueOf(ref.substring(SPRITE.length()));
				spriteManager.getSpriteAsync(icon.spriteId, 0, img ->
					SwingUtilities.invokeLater(() -> setIfWanted(label, key, finish(img, dim, key))));
			}
			else if (ref.startsWith(ITEM))
			{
				int id = Integer.parseInt(ref.substring(ITEM.length()));
				AsyncBufferedImage img = itemManager.getImage(id);
				img.onLoaded(() -> SwingUtilities.invokeLater(() -> setIfWanted(label, key, finish(img, dim, key))));
			}
		}
		catch (IllegalArgumentException e)
		{
			// Unknown skill/boss (e.g. renamed in a later RuneLite) or bad id: keep the plugin icon.
		}
	}

	/**
	 * A goal's icon as an image for the in-game overlay (v1.4). Shows the plugin icon until a slow image
	 * has loaded. Safe from the client thread.
	 */
	public BufferedImage image(String ref)
	{
		String key = ref == null ? "" : ref;
		BufferedImage known = images.get(key);
		if (known != null)
		{
			return known;
		}
		BufferedImage placeholder = toImage(finish(fallback, false, null));
		images.put(key, placeholder);
		if (ref == null)
		{
			return placeholder;
		}
		try
		{
			if (ref.startsWith(SKILL))
			{
				Skill skill = Skill.valueOf(ref.substring(SKILL.length()));
				images.put(key, toImage(finish(skillIconManager.getSkillImage(skill, false), false, null)));
			}
			else if (ref.startsWith(BOSS))
			{
				HiscoreSkill boss = HiscoreSkill.valueOf(ref.substring(BOSS.length()));
				spriteManager.getSpriteAsync(boss.getSpriteId(), 0, img -> images.put(key, toImage(finish(img, false, null))));
			}
			else if (ref.startsWith(SPRITE))
			{
				GameIcon icon = GameIcon.valueOf(ref.substring(SPRITE.length()));
				spriteManager.getSpriteAsync(icon.spriteId, 0, img -> images.put(key, toImage(finish(img, false, null))));
			}
			else if (ref.startsWith(ITEM))
			{
				AsyncBufferedImage img = itemManager.getImage(Integer.parseInt(ref.substring(ITEM.length())));
				if (img != null)
				{
					img.onLoaded(() -> images.put(key, toImage(finish(img, false, null))));
				}
			}
		}
		catch (IllegalArgumentException e)
		{
			// Unknown skill/boss or bad id: keep the plugin icon.
		}
		return images.get(key);
	}

	private static BufferedImage toImage(ImageIcon icon)
	{
		return (BufferedImage) icon.getImage();
	}

	private static void setIfWanted(JLabel label, String key, ImageIcon icon)
	{
		if (key.equals(label.getClientProperty(WANTED)))
		{
			label.setIcon(icon);
		}
	}

	/**
	 * Fit the image in a SIZE square (keeping its shape), half grey it if asked, and cache it.
	 */
	private ImageIcon finish(BufferedImage src, boolean dim, String cacheKey)
	{
		if (src == null)
		{
			src = fallback;
		}
		double scale = Math.min(1.0, Math.min((double) SIZE / src.getWidth(), (double) SIZE / src.getHeight()));
		int w = Math.max(1, (int) Math.round(src.getWidth() * scale));
		int h = Math.max(1, (int) Math.round(src.getHeight() * scale));
		BufferedImage out = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		int x = (SIZE - w) / 2;
		int y = (SIZE - h) / 2;
		if (dim)
		{
			// About half greyed: a faded grey copy with the colours showing through at half strength.
			g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f));
			g.drawImage(ImageUtil.grayscaleImage(src), x, y, w, h, null);
			g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
		}
		g.drawImage(src, x, y, w, h, null);
		g.dispose();
		ImageIcon icon = new ImageIcon(out);
		if (cacheKey != null)
		{
			cache.put(cacheKey, icon);
		}
		return icon;
	}
}
