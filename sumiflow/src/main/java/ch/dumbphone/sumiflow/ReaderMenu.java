package ch.dumbphone.sumiflow;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.reader.ReaderSettings;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Ui;

/**
 * The panel a tap in the middle of the page opens: table of contents, bookmarks, highlights and search; text size,
 * line spacing, margins, font and alignment; the way back to the page a jump left, and to the library.
 */
final class ReaderMenu extends LinearLayout {
    interface Listener {
        void apply(ReaderSettings settings);

        void close();

        void showContents();

        void showBookmarks();

        void showHighlights();

        void search();

        /** A page or a share of the book, typed or chosen with a slider. */
        void askPlace();

        /** Back to the page a jump left. */
        void back();
    }

    private final Listener listener;
    private ReaderSettings settings;
    private final TextView spacing;
    private final TextView margins;
    private final TextView font;
    private final TextView alignment;
    private final TextView back;

    ReaderMenu(Context context, ReaderSettings start, Listener listener) {
        super(context);
        this.listener = listener;
        this.settings = start;
        setOrientation(VERTICAL);
        setBackground(Ui.rounded(Palette.CARD, Ui.dp(context, 18)));
        int pad = Ui.dp(context, 16);
        setPadding(pad, pad, pad, pad);
        LinearLayout go = new LinearLayout(context);
        go.addView(button("Sommaire", v -> listener.showContents()), new LayoutParams(0, -2, 1f));
        go.addView(button("Aller à…", v -> listener.askPlace()), new LayoutParams(0, -2, 1f));
        go.addView(button("Chercher", v -> listener.search()), new LayoutParams(0, -2, 1f));
        addView(go, Ui.matchWidth());
        LinearLayout marks = new LinearLayout(context);
        marks.addView(button("Signets", v -> listener.showBookmarks()), new LayoutParams(0, -2, 1f));
        marks.addView(button("Notes", v -> listener.showHighlights()), new LayoutParams(0, -2, 1f));
        addView(marks, Ui.matchWidth());
        LinearLayout sizes = new LinearLayout(context);
        sizes.addView(button("A−", v -> apply(settings.withSize(-1))), new LayoutParams(0, -2, 1f));
        sizes.addView(button("A+", v -> apply(settings.withSize(+1))), new LayoutParams(0, -2, 1f));
        addView(sizes, Ui.matchWidth());
        spacing = button("", v -> apply(settings.nextSpacing()));
        margins = button("", v -> apply(settings.nextMargin()));
        font = button("", v -> apply(settings.withFont(settings.font.next())));
        alignment = button("", v -> apply(settings.nextAlignment()));
        addView(spacing, Ui.matchWidth());
        addView(margins, Ui.matchWidth());
        addView(font, Ui.matchWidth());
        addView(alignment, Ui.matchWidth());
        back = button("‹  Retour à la page quittée", v -> listener.back());
        addView(back, Ui.matchWidth());
        addView(button("‹  Bibliothèque", v -> listener.close()), Ui.matchWidth());
        showLabels();
    }

    private TextView button(String label, View.OnClickListener action) {
        TextView button = Ui.text(getContext(), label, 17, Font.MEDIUM, Palette.LABEL);
        button.setGravity(Gravity.CENTER);
        int pad = Ui.dp(getContext(), 13);
        button.setPadding(pad / 4, pad, pad / 4, pad);
        button.setSingleLine(true);
        button.setBackground(Ui.pressable(getContext()));
        button.setOnClickListener(action);
        return button;
    }

    private void apply(ReaderSettings next) {
        settings = next;
        showLabels();
        listener.apply(next);
    }

    /** « Retour » shows only once a jump has left a page. */
    void showBack(boolean shown) {
        back.setVisibility(shown ? VISIBLE : GONE);
    }

    private void showLabels() {
        spacing.setText("Interligne : " + settings.spacingLabel());
        margins.setText("Marges : " + settings.marginLabel());
        font.setText("Police : " + settings.font.label);
        alignment.setText("Alignement : " + settings.alignmentLabel());
    }
}
