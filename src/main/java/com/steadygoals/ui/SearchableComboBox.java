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

import com.steadygoals.util.Search;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * A drop-down sorted A to Z that filters as you type. Clicking the box opens the whole list (with the current choice
 * highlighted and its text selected, so typing replaces it); typing narrows the list, short names included
 * ("rc" finds Runecraft, see {@link Search}).
 */
class SearchableComboBox<T> extends JComboBox<Object>
{
	private final List<T> items;
	private final boolean allowFreeText;
	private final boolean sortAToZ;
	private final JTextField editor;
	private boolean updating;

	/**
	 * @param allowFreeText true if the player may type something not in the list (e.g. a boss name)
	 */
	SearchableComboBox(List<T> values, boolean allowFreeText)
	{
		this(values, allowFreeText, true);
	}

	/**
	 * @param sortAToZ false to keep the list in the order given (e.g. diary tiers Easy to Elite)
	 */
	SearchableComboBox(List<T> values, boolean allowFreeText, boolean sortAToZ)
	{
		this.items = new ArrayList<>(values);
		this.sortAToZ = sortAToZ;
		if (sortAToZ)
		{
			this.items.sort(Comparator.comparing(v -> v.toString().toLowerCase(Locale.ROOT)));
		}
		this.allowFreeText = allowFreeText;
		setModel(new DefaultComboBoxModel<>(items.toArray()));
		setEditable(true);
		setMaximumRowCount(12);
		editor = (JTextField) getEditor().getEditorComponent();
		// Clicking in the text box opens the list too, not just the arrow.
		editor.addMouseListener(new java.awt.event.MouseAdapter()
		{
			@Override
			public void mousePressed(java.awt.event.MouseEvent e)
			{
				if (isEnabled() && !isPopupVisible())
				{
					showWholeList();
				}
			}
		});
		Ui.onTextChange(editor, this::scheduleFilter);
	}

	/**
	 * Show every entry again, keep the current choice highlighted, and select the text so typing starts afresh.
	 */
	private void showWholeList()
	{
		Object current = selectedValue();
		String text = editor.getText();
		updating = true;
		try
		{
			setModel(new DefaultComboBoxModel<>(items.toArray()));
			setSelectedItem(current != null ? current : null);
			editor.setText(current != null ? current.toString() : text);
		}
		finally
		{
			updating = false;
		}
		SwingUtilities.invokeLater(() ->
		{
			editor.selectAll();
			if (isShowing())
			{
				showPopup();
			}
		});
	}

	private void scheduleFilter()
	{
		if (!updating)
		{
			SwingUtilities.invokeLater(this::filter);
		}
	}

	private void filter()
	{
		if (updating || !editor.isFocusOwner())
		{
			return;
		}
		String text = editor.getText();
		List<Object> matches = new ArrayList<>();
		for (T item : items)
		{
			if (Search.matches(item.toString(), text))
			{
				matches.add(item);
			}
		}

		updating = true;
		try
		{
			setModel(new DefaultComboBoxModel<>(matches.toArray()));
			setSelectedItem(null);
			editor.setText(text);
			editor.setCaretPosition(text.length());
		}
		finally
		{
			updating = false;
		}
		if (isShowing())
		{
			setPopupVisible(!matches.isEmpty());
		}
	}

	/**
	 * Replace the list (e.g. groups were added or renamed). Does nothing if it's unchanged, so a refresh doesn't
	 * disturb someone typing.
	 */
	void setItems(List<T> values)
	{
		List<T> next = new ArrayList<>(values);
		if (sortAToZ)
		{
			next.sort(Comparator.comparing(v -> v.toString().toLowerCase(Locale.ROOT)));
		}
		if (next.equals(items))
		{
			return;
		}
		T current = selectedValue();
		items.clear();
		items.addAll(next);
		select(current != null && items.contains(current) ? current : null);
	}

	/**
	 * True while the list or text is being changed by code rather than by the player.
	 */
	boolean isUpdating()
	{
		return updating;
	}

	/**
	 * Select an item programmatically and show the full list again.
	 */
	void select(Object value)
	{
		updating = true;
		try
		{
			setModel(new DefaultComboBoxModel<>(items.toArray()));
			setSelectedItem(value);
			editor.setText(value == null ? "" : value.toString());
		}
		finally
		{
			updating = false;
		}
	}

	/**
	 * The chosen list entry, or null if the text matches none.
	 */
	@SuppressWarnings("unchecked")
	T selectedValue()
	{
		String text = editor.getText().trim();
		for (T item : items)
		{
			if (item.toString().equalsIgnoreCase(text))
			{
				return item;
			}
		}
		Object selected = getSelectedItem();
		if (selected != null && items.contains(selected) && selected.toString().equalsIgnoreCase(text))
		{
			return (T) selected;
		}
		if (getItemCount() == 1 && !text.isEmpty())
		{
			return (T) getItemAt(0);
		}
		return null;
	}

	/**
	 * What the player typed, for lists that allow free text.
	 */
	String text()
	{
		T value = selectedValue();
		if (value != null)
		{
			return value.toString();
		}
		return allowFreeText ? editor.getText().trim() : "";
	}
}
