package ch.dumbphone.launcher;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.core.notes.Checklist;
import ch.dumbphone.core.notes.NoteSearch;
import ch.dumbphone.core.notes.NoteText;
import ch.dumbphone.core.notes.Trash;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Slides;
import ch.dumbphone.ui.Tabs;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Set;

/** Notes, pinned first then newest; a search field; a trash kept thirty days. */
public class NotesActivity extends ThemedActivity {
    private static final int NOTES = 0;

    private Store store;
    private EditText search;
    private Tabs tabs;
    private View newNote;
    /** The cards under the tabs; rebuilt on every refresh. */
    private LinearLayout list;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        exitWith(Slides.FROM_LEFT, Slides.TO_RIGHT);
        LinearLayout page = Ui.scrollingPage(this);
        page.addView(Ui.largeTitle(this, "Notes"));
        page.addView(searchField(), Ui.matchWidth());
        page.addView(Ui.gap(this, 10));
        tabs = Tabs.of(this, this::refresh, "Notes", "Corbeille");
        page.addView(tabs, Ui.matchWidth());
        page.addView(Ui.gap(this, 14));
        newNote = newNoteButton();
        page.addView(newNote, Ui.matchWidth());
        list = Ui.column(this);
        page.addView(list, Ui.matchWidth());
    }

    @Override protected void onShow() {
        refresh();
    }

    /** Notes sit left of home: a swipe to the right goes back. */
    @Override protected boolean onSwipe(Swipe swipe) {
        return closeOn(swipe, Swipe.RIGHT);
    }

    private View searchField() {
        search = new EditText(this);
        search.setHint("Rechercher");
        search.setSingleLine(true);
        search.setTextColor(Palette.LABEL);
        search.setHintTextColor(Palette.SECONDARY);
        search.setTypeface(Font.REGULAR.typeface(this));
        search.setBackground(Ui.rounded(Palette.CARD, Ui.dp(this, 10)));
        int pad = Ui.dp(this, 12);
        search.setPadding(pad, pad, pad, pad);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override public void afterTextChanged(Editable s) {
                refresh();
            }
        });
        return search;
    }

    private View newNoteButton() {
        TextView button = Ui.text(this, "+  Nouvelle note", 17, Font.MEDIUM, Palette.ACCENT);
        int pad = Ui.dp(this, 18);
        button.setPadding(pad, pad, pad, pad);
        button.setBackground(Ui.card(this));
        button.setOnClickListener(v -> startActivity(new Intent(this, NoteActivity.class)));
        LinearLayout.LayoutParams below = Ui.matchWidth();
        below.bottomMargin = Ui.dp(this, 14);
        button.setLayoutParams(below);
        return button;
    }

    private void refresh() {
        list.removeAllViews();
        boolean notes = tabs.selected() == NOTES;
        showNewNoteButton(notes);
        if (notes) showNotes(); else showTrash();
    }

    private void showNewNoteButton(boolean visible) {
        newNote.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void showNotes() {
        Set<String> pinned = store.pinnedNotes();
        String query = search.getText().toString();
        for (File note : NoteFiles.all(pinned)) addIfFound(note, NoteFiles.read(note), query, pinned);
    }

    private void addIfFound(File note, String content, String query, Set<String> pinned) {
        if (!NoteSearch.matches(content, query)) return;
        View card = card(content, details(note, content), pinned.contains(note.getName()));
        card.setOnClickListener(v -> startActivity(new Intent(this, NoteActivity.class)
                .putExtra(NoteActivity.EXTRA_FILE, note.getPath())));
        card.setOnLongClickListener(v -> noteActions(note, pinned.contains(note.getName())));
        addCard(card);
    }

    /** Date, plus the ticked boxes when the note is a list. */
    private static String details(File note, String content) {
        String date = new SimpleDateFormat("d MMM, HH:mm", Locale.FRENCH).format(new Date(note.lastModified()));
        int[] boxes = Checklist.progress(content);
        return boxes[1] == 0 ? date : date + "  ·  " + boxes[0] + "/" + boxes[1] + " cochées";
    }

    private boolean noteActions(File note, boolean pinned) {
        String[] actions = {pinned ? "Désépingler" : "Épingler en haut", "Mettre à la corbeille"};
        new AlertDialog.Builder(this, Palette.dialogTheme())
                .setTitle(NoteText.title(NoteFiles.read(note)))
                .setItems(actions, (d, which) -> act(note, which))
                .show();
        return true;
    }

    private void act(File note, int which) {
        if (which == 0) {
            store.togglePinnedNote(note.getName());
        } else {
            NoteFiles.moveToTrash(note);
            Toast.makeText(this, "Dans la corbeille pour 30 jours", Toast.LENGTH_SHORT).show();
        }
        refresh();
    }

    private void showTrash() {
        long now = System.currentTimeMillis();
        for (File trashed : NoteFiles.trashed()) {
            String content = NoteFiles.read(trashed);
            View card = card(content, Trash.left(Trash.deletedAt(trashed.getName()), now), false);
            card.setOnClickListener(v -> trashActions(trashed));
            addCard(card);
        }
    }

    private void trashActions(File trashed) {
        new AlertDialog.Builder(this, Palette.dialogTheme())
                .setTitle(NoteText.title(NoteFiles.read(trashed)))
                .setPositiveButton("Restaurer", (d, w) -> {
                    NoteFiles.restore(trashed);
                    refresh();
                })
                .setNeutralButton("Supprimer définitivement", (d, w) -> {
                    trashed.delete();
                    refresh();
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private View card(String content, String details, boolean pinned) {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.card(this));
        int pad = Ui.dp(this, 18);
        card.setPadding(pad, pad, pad, pad);
        markIfPinned(card, pinned);
        card.addView(Ui.text(this, NoteText.title(content), 17, Font.MEDIUM, Palette.LABEL));
        card.addView(Ui.gap(this, 6));
        TextView preview = Ui.text(this, NoteText.preview(content), 14, Font.REGULAR, Palette.SECONDARY);
        preview.setSingleLine(true);
        preview.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(preview);
        card.addView(Ui.gap(this, 8));
        card.addView(Ui.text(this, details, 12, Font.MEDIUM, Palette.TERTIARY));
        return card;
    }

    private void markIfPinned(LinearLayout card, boolean pinned) {
        if (!pinned) return;
        card.addView(Ui.text(this, "ÉPINGLÉE", 11, Font.MEDIUM, Palette.ACCENT));
        card.addView(Ui.gap(this, 6));
    }

    private void addCard(View card) {
        list.addView(card, Ui.matchWidth());
        list.addView(Ui.gap(this, 10));
    }
}
