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

import com.steadygoals.SteadyGoalsPlugin;
import com.steadygoals.data.GoalStore;
import com.steadygoals.data.SaveCodec;
import java.awt.BorderLayout;
import java.awt.Component;
import java.io.BufferedReader;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import net.runelite.client.util.Filepath;

/**
 * The panel's "..." menu: export goals to a file, import them, or restore an automatic backup.
 * Also the "Start fresh" confirmation for saved goals that couldn't be read.
 */
final class DataMenu
{
	/**
	 * Export files are a few hundred KB at most; refuse anything far bigger.
	 */
	private static final long MAX_IMPORT_BYTES = 20L * 1024 * 1024;

	private final Component parent;
	private final SteadyGoalsPlugin plugin;

	private DataMenu(Component parent, SteadyGoalsPlugin plugin)
	{
		this.parent = parent;
		this.plugin = plugin;
	}

	/**
	 * Show the menu under {@code button}. Dialogs open over {@code parent}.
	 */
	static void show(JComponent button, Component parent, SteadyGoalsPlugin plugin)
	{
		DataMenu d = new DataMenu(parent, plugin);
		JPopupMenu menu = Modern.menu();
		JMenuItem export = Modern.item("Export goals to file...", Modern.Glyph.FILE, false, null);
		export.addActionListener(e -> d.exportToFile());
		JMenuItem importItem = Modern.item("Import goals from file...", Modern.Glyph.FILE, false, null);
		importItem.addActionListener(e -> d.importFromFile());
		JMenuItem restore = Modern.item("Restore a backup...", Modern.Glyph.RESTORE, false, null);
		restore.addActionListener(e -> d.chooseBackup());
		menu.add(export);
		menu.add(importItem);
		menu.add(restore);
		menu.show(button, 0, button.getHeight());
	}

	private void exportToFile()
	{
		Filepath file = pickFile(new Filepath.Chooser()
			.setIsSave()
			.setDialogTitle("Export goals")
			.setFileName("steady-goals-" + LocalDate.now() + ".json"));
		if (file == null)
		{
			return;
		}
		if (file.exists() && !Modern.confirm(parent, "Export goals", file.getFileName() + " already exists. Replace it?",
			"Replace", false))
		{
			return;
		}
		try
		{
			file.write(plugin.exportJson());
			Modern.message(parent, "Export goals", "Saved your goals to " + file.getFileName() + ".");
		}
		catch (IOException ex)
		{
			Modern.message(parent, "Export goals", "Couldn't save the file: " + ex.getMessage());
		}
	}

	/**
	 * Show a file dialog for Steady Goals backups (*.json). Returns null if cancelled.
	 */
	private Filepath pickFile(Filepath.Chooser chooser)
	{
		List<Filepath> picked = chooser
			.setAcceptsFiles()
			.addExtensionFilter("Steady Goals backup (*.json)", "json")
			.setDefaultExtension("json")
			.showDialog(parent);
		return picked == null || picked.isEmpty() ? null : picked.get(0);
	}

	private static String readText(Filepath file) throws IOException
	{
		StringBuilder text = new StringBuilder();
		char[] buf = new char[8192];
		try (BufferedReader reader = file.openBufferedReader())
		{
			int n;
			while ((n = reader.read(buf)) != -1)
			{
				text.append(buf, 0, n);
			}
		}
		return text.toString();
	}

	private void importFromFile()
	{
		Filepath file = pickFile(new Filepath.Chooser()
			.setIsOpen()
			.setDialogTitle("Import goals"));
		if (file == null)
		{
			return;
		}
		SaveCodec.SaveData data;
		try
		{
			if (file.size() > MAX_IMPORT_BYTES)
			{
				throw new IllegalArgumentException("That file is too big to be a Steady Goals backup.");
			}
			data = plugin.parseImport(readText(file));
		}
		catch (IOException | IllegalArgumentException ex)
		{
			Modern.message(parent, "Import goals", ex.getMessage());
			return;
		}
		if (data.goals.isEmpty())
		{
			Modern.message(parent, "Import goals", "That file has no goals in it.");
			return;
		}

		boolean replace = true;
		if (plugin.hasGoals())
		{
			String[] options = {"Cancel", "Replace my goals", "Add to my goals"};
			int choice = Modern.show(parent, "Import goals", Modern.text("The file has " + data.goals.size() + " goals.\n\n"
				+ "Add keeps your goals and adds any from the file you don't already have.\n"
				+ "Replace swaps your goals for the file's. Your current goals are backed up first "
				+ "(... > Restore a backup)."), options, false);
			if (choice != 1 && choice != 2)
			{
				return;
			}
			replace = choice == 1;
		}
		plugin.importData(data, replace, added ->
			Modern.message(parent, "Import goals", added == 0 ? "No new goals: you already had all of them."
				: "Imported " + added + (added == 1 ? " goal." : " goals.")));
	}

	private void chooseBackup()
	{
		List<GoalStore.BackupInfo> backups = plugin.listBackups();
		if (backups.isEmpty())
		{
			Modern.message(parent, "Restore a backup", "No backups yet. A backup is made automatically each day "
				+ "you use the plugin, before updates and before imports.");
			return;
		}
		String[] labels = new String[backups.size()];
		DateTimeFormatter fmt = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH);
		for (int i = 0; i < backups.size(); i++)
		{
			GoalStore.BackupInfo b = backups.get(i);
			String when = b.savedAt > 0
				? fmt.format(Instant.ofEpochMilli(b.savedAt).atZone(ZoneId.systemDefault())) : "unknown date";
			labels[i] = b.label + " (" + when + ", " + b.goalCount + (b.goalCount == 1 ? " goal)" : " goals)");
		}
		JComboBox<String> box = new JComboBox<>(labels);
		JPanel content = new JPanel(new BorderLayout(0, 8));
		content.add(Modern.text("Restoring replaces your current goals. Your current goals are backed up first, "
			+ "so you can switch back with \"Before last import/restore\"."), BorderLayout.NORTH);
		content.add(box, BorderLayout.CENTER);
		if (!Modern.ask(parent, "Restore a backup", content, "Restore"))
		{
			return;
		}
		GoalStore.BackupInfo chosen = backups.get(box.getSelectedIndex());
		plugin.restoreBackup(chosen.key, error ->
		{
			if (error != null)
			{
				Modern.message(parent, "Restore a backup", error);
			}
		});
	}

	static void confirmStartFresh(Component parent, SteadyGoalsPlugin plugin)
	{
		if (Modern.confirm(parent, "Start fresh?", "Start with an empty goal list? The unreadable data stays saved as "
			+ "a backup and can still be exported (... > Export).", "Start fresh", true))
		{
			plugin.startFresh();
		}
	}
}
