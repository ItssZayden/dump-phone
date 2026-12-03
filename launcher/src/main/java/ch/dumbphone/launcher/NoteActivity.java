package ch.dumbphone.launcher;

import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import ch.dumbphone.core.notes.Checklist;
import ch.dumbphone.core.notes.NoteFont;
import ch.dumbphone.core.notes.NoteText;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.TimeZone;

/**
 * One note. A note with boxes opens as a list to tick; "Modifier" turns it into text to edit. A new
 * note opens ready to type. Everything is saved when leaving; an emptied note is deleted.
 */
public class NoteActivity extends ThemedActivity {
    static final String EXTRA_FILE = "file";

    private Store store;
    /** Null until a new note gets its first words. */
    private File file;
    private String content;
    private boolean editing;
    private FrameLayout body;
    private EditText editor;
    private TextView modeButton, boxButton;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        file = fileOf(getIntent().getStringExtra(EXTRA_FILE));
        content = contentOf(file);
        setContentView(buildScreen());
        show(Checklist.progress(content)[1] == 0);
    }

    /** No path means a new note. */
    private static File fileOf(String path) {
        return path == null ? null : new File(path);
    }

    private static String contentOf(File note) {
        return note == null ? "" : NoteFiles.read(note);
    }

    private View buildScreen() {
        LinearLayout root = Ui.column(this);
        int side = Ui.dp(this, 20);
        root.setPadding(side, Ui.dp(this, 14), side, 0);
        root.addView(header(), Ui.matchWidth());
        body = new FrameLayout(this);
        root.addView(body, new LinearLayout.LayoutParams(-1, 0, 1f));
        editor = buildEditor();
        return root;
    }

    private View header() {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = Ui.text(this, "‹  Notes", 17, Font.REGULAR, Palette.ACCENT);
        back.setPadding(0, Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 12));
        back.setOnClickListener(v -> finish());
        bar.addView(back, new LinearLayout.LayoutParams(0, -2, 1f));
        boxButton = Ui.text(this, "☐  Case", 15, Font.MEDIUM, Palette.ACCENT);
        boxButton.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 12));
        boxButton.setOnClickListener(v -> insertBox());
        bar.addView(boxButton);
        modeButton = Ui.text(this, "", 17, Font.MEDIUM, Palette.ACCENT);
        modeButton.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), 0, Ui.dp(this, 12));
        modeButton.setOnClickListener(v -> show(!editing));
        bar.addView(modeButton);
        return bar;
    }

    private EditText buildEditor() {
        EditText field = new EditText(this);
        field.setBackground(null);
        field.setGravity(Gravity.TOP);
        style(field);
        field.setTextColor(Palette.LABEL);
        field.setHintTextColor(Palette.TERTIARY);
        field.setHint("Écrivez…  (☐ Case ajoute une case à cocher)");
        field.setLineSpacing(Ui.dp(this, 4), 1f);
        return field;
    }

    /** The size and font chosen in the settings. */
    private void style(TextView text) {
        text.setTextSize(store.noteSize().sp);
        text.setTypeface(store.noteFont() == NoteFont.MONO ? Typeface.MONOSPACE : Font.REGULAR.typeface(this));
    }

    /** Switches between the list to tick and the text to edit, keeping what was typed. */
    private void show(boolean edit) {
        takeEditorText();
        editing = edit;
        body.removeAllViews();
        if (edit) showEditor(); else showList();
    }

    private void takeEditorText() {
        if (editing) content = editor.getText().toString();
    }

    private void showEditor() {
        modeButton.setText("Terminé");
        boxButton.setVisibility(View.VISIBLE);
        editor.setText(content);
        body.addView(editor, new FrameLayout.LayoutParams(-1, -1));
        editor.requestFocus();
        ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(editor, 0);
    }

    private void showList() {
        modeButton.setText("Modifier");
        boxButton.setVisibility(View.GONE);
        LinearLayout lines = Ui.column(this);
        List<Checklist.Line> parsed = Checklist.lines(content);
        for (int i = 0; i < parsed.size(); i++) lines.addView(lineView(parsed.get(i), i), Ui.matchWidth());
        ScrollView scroll = new ScrollView(this);
        scroll.addView(lines);
        body.addView(scroll);
    }

    private View lineView(Checklist.Line line, final int index) {
        TextView view = new TextView(this);
        style(view);
        view.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        if (line.kind == Checklist.Kind.TEXT) {
            view.setText(line.text);
            view.setTextColor(Palette.LABEL);
            view.setOnClickListener(v -> show(true));
        } else {
            box(view, line);
            view.setOnClickListener(v -> toggle(index));
        }
        return view;
    }

    /** A ring for an open box; a filled dot and struck-through grey text for a ticked one. */
    private void box(TextView view, Checklist.Line line) {
        if (line.kind == Checklist.Kind.DONE) ticked(view, line.text); else open(view, line.text);
    }

    private static void open(TextView view, String text) {
        view.setText("○   " + text);
        view.setTextColor(Palette.LABEL);
    }

    private static void ticked(TextView view, String text) {
        view.setText("●   " + text);
        view.setTextColor(Palette.SECONDARY);
        view.setPaintFlags(view.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
    }

    private void toggle(int index) {
        content = Checklist.toggle(content, index);
        save(content);
        show(false);
    }

    private void insertBox() {
        int cursor = editor.getSelectionStart();
        String before = editor.getText().toString();
        String after = Checklist.insertBox(before, Math.max(cursor, 0));
        editor.setText(after);
        editor.setSelection(Math.min(after.length(), Math.max(cursor, 0) + after.length() - before.length()));
    }

    @Override protected void onPause() {
        super.onPause();
        takeEditorText();
        save(content);
    }

    private void save(String text) {
        if (NoteText.isBlank(text)) deleteIfSaved(); else write(text);
    }

    private void write(String text) {
        try {
            NoteFiles.write(fileForSaving(), text);
        } catch (IOException e) {
            Toast.makeText(this, "Note non enregistrée : " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private File fileForSaving() {
        if (file == null) {
            file = new File(NoteFiles.folder(), NoteText.fileName(System.currentTimeMillis(), TimeZone.getDefault()));
        }
        return file;
    }

    private void deleteIfSaved() {
        if (file != null) file.delete();
    }
}
