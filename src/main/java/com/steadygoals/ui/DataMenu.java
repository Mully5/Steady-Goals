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
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.filechooser.FileNameExtensionFilter;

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
		JPopupMenu menu = new JPopupMenu();
		JMenuItem export = new JMenuItem("Export goals to file...");
		export.addActionListener(e -> d.exportToFile());
		JMenuItem importItem = new JMenuItem("Import goals from file...");
		importItem.addActionListener(e -> d.importFromFile());
		JMenuItem restore = new JMenuItem("Restore a backup...");
		restore.addActionListener(e -> d.chooseBackup());
		menu.add(export);
		menu.add(importItem);
		menu.add(restore);
		menu.show(button, 0, button.getHeight());
	}

	private void exportToFile()
	{
		JFileChooser chooser = new JFileChooser();
		chooser.setDialogTitle("Export goals");
		chooser.setFileFilter(new FileNameExtensionFilter("Steady Goals backup (*.json)", "json"));
		chooser.setSelectedFile(new File("steady-goals-" + LocalDate.now() + ".json"));
		if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION)
		{
			return;
		}
		File file = chooser.getSelectedFile();
		if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".json"))
		{
			file = new File(file.getParentFile(), file.getName() + ".json");
		}
		if (file.exists() && JOptionPane.showConfirmDialog(parent, file.getName() + " already exists. Replace it?",
			"Export goals", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
		{
			return;
		}
		try
		{
			Files.write(file.toPath(), plugin.exportJson().getBytes(StandardCharsets.UTF_8));
			JOptionPane.showMessageDialog(parent, "Saved your goals to " + file.getName() + ".",
				"Export goals", JOptionPane.INFORMATION_MESSAGE);
		}
		catch (IOException ex)
		{
			JOptionPane.showMessageDialog(parent, "Couldn't save the file: " + ex.getMessage(),
				"Export goals", JOptionPane.ERROR_MESSAGE);
		}
	}

	private void importFromFile()
	{
		JFileChooser chooser = new JFileChooser();
		chooser.setDialogTitle("Import goals");
		chooser.setFileFilter(new FileNameExtensionFilter("Steady Goals backup (*.json)", "json"));
		if (chooser.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION)
		{
			return;
		}
		File file = chooser.getSelectedFile();
		SaveCodec.SaveData data;
		try
		{
			if (file.length() > MAX_IMPORT_BYTES)
			{
				throw new IllegalArgumentException("That file is too big to be a Steady Goals backup.");
			}
			String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
			data = plugin.parseImport(text);
		}
		catch (IOException | IllegalArgumentException ex)
		{
			JOptionPane.showMessageDialog(parent, ex.getMessage(), "Import goals", JOptionPane.ERROR_MESSAGE);
			return;
		}
		if (data.goals.isEmpty())
		{
			JOptionPane.showMessageDialog(parent, "That file has no goals in it.", "Import goals",
				JOptionPane.INFORMATION_MESSAGE);
			return;
		}

		boolean replace = true;
		if (plugin.hasGoals())
		{
			Object[] options = {"Add to my goals", "Replace my goals", "Cancel"};
			int choice = JOptionPane.showOptionDialog(parent,
				"<html><body style='width:220px'>The file has " + data.goals.size() + " goals.<br><br>"
					+ "<b>Add</b> keeps your goals and adds any from the file you don't already have.<br>"
					+ "<b>Replace</b> swaps your goals for the file's. Your current goals are backed up first "
					+ "(... &gt; Restore a backup).</body></html>",
				"Import goals", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
			if (choice != 0 && choice != 1)
			{
				return;
			}
			replace = choice == 1;
		}
		plugin.importData(data, replace, added ->
			JOptionPane.showMessageDialog(parent, added == 0 ? "No new goals: you already had all of them."
				: "Imported " + added + (added == 1 ? " goal." : " goals."), "Import goals",
				JOptionPane.INFORMATION_MESSAGE));
	}

	private void chooseBackup()
	{
		List<GoalStore.BackupInfo> backups = plugin.listBackups();
		if (backups.isEmpty())
		{
			JOptionPane.showMessageDialog(parent,
				"<html><body style='width:220px'>No backups yet. A backup is made automatically each day "
					+ "you use the plugin, before updates and before imports.</body></html>",
				"Restore a backup", JOptionPane.INFORMATION_MESSAGE);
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
		content.add(new JLabel("<html><body style='width:240px'>Restoring replaces your current goals. "
			+ "Your current goals are backed up first, so you can switch back with "
			+ "\"Before last import/restore\".</body></html>"), BorderLayout.NORTH);
		content.add(box, BorderLayout.CENTER);
		if (JOptionPane.showConfirmDialog(parent, content, "Restore a backup", JOptionPane.OK_CANCEL_OPTION,
			JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION)
		{
			return;
		}
		GoalStore.BackupInfo chosen = backups.get(box.getSelectedIndex());
		plugin.restoreBackup(chosen.key, error ->
		{
			if (error != null)
			{
				JOptionPane.showMessageDialog(parent, error, "Restore a backup", JOptionPane.ERROR_MESSAGE);
			}
		});
	}

	static void confirmStartFresh(Component parent, SteadyGoalsPlugin plugin)
	{
		if (JOptionPane.showConfirmDialog(parent,
			"<html><body style='width:220px'>Start with an empty goal list? The unreadable data stays saved as "
				+ "a backup and can still be exported (... &gt; Export).</body></html>",
			"Start fresh", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
		{
			plugin.startFresh();
		}
	}
}
