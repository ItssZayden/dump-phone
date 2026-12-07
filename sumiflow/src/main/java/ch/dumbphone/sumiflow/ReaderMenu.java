package ch.dumbphone.sumiflow;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import ch.dumbphone.core.reader.Comfort;
import ch.dumbphone.core.reader.ReaderSettings;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Ui;

/**
 * The panel a tap in the middle of the page opens: table of contents, bookmarks, highlights and search; text size,
 * line spacing, margins (sides, top and bottom), weight, font and alignment; night, light, pages turned by themselves, the screen sideways and a
 * timer; the way back to the page a jump left, and to the library. Two or three buttons a row, so it fits the
 * screen; held sideways, it scrolls.
 */
final class ReaderMenu extends ScrollView {
    interface Listener {
        void apply(ReaderSettings settings);

        void comfort(Comfort comfort);

        /** The timer set to {@code minutes} from now; 0 stops it. */
        void timer(int minutes);

        void close();

        void showContents();

        void showBookmarks();

        void showHighlights();

        void search();

        /** A page or a share of the book, typed or chosen with a slider. */
        void askPlace();

        /** Back to the page a jump left. */
        void back();

        /** KOReader's « Éclairage ». */
        void chooseLight();
    }

    private final Listener listener;
    private final LinearLayout column;
    private ReaderSettings settings;
    private Comfort comfort;
    private int minutes;
    private final TextView spacing;
    private final TextView margins;
    private final TextView vertical;
    private final TextView weight;
    private final TextView font;
    private final TextView alignment;
    private final TextView night;
    private final TextView light;
    private final TextView turn;
    private final TextView landscape;
    private final TextView timer;
    private final TextView back;

    ReaderMenu(Context context, ReaderSettings start, Comfort comfort, Listener listener) {
        super(context);
        this.listener = listener;
        this.settings = start;
        this.comfort = comfort;
        column = Ui.column(context);
        setBackground(Ui.rounded(Palette.CARD, Ui.dp(context, 18)));
        int pad = Ui.dp(context, 10);
        column.setPadding(pad, pad, pad, pad);
        addView(column, new LayoutParams(-1, -2));
        row(button("Sommaire", v -> listener.showContents()), button("Aller à…", v -> listener.askPlace()),
                button("Chercher", v -> listener.search()));
        night = button("", v -> comfort(this.comfort.nextNight()));
        row(button("Signets", v -> listener.showBookmarks()), button("Notes", v -> listener.showHighlights()), night);
        row(button("A−", v -> apply(settings.withSize(-1))), button("A+", v -> apply(settings.withSize(+1))));
        spacing = button("", v -> pick("Interligne", ReaderSettings.spacingLabels(), settings.spacing,
                at -> apply(settings.withSpacing(at))));
        margins = button("", v -> pick("Marges des côtés", ReaderSettings.marginLabels(), settings.margin,
                at -> apply(settings.withMargin(at))));
        row(spacing, margins);
        vertical = button("", v -> pick("Marges en haut et en bas", ReaderSettings.verticalLabels(),
                settings.vertical, at -> apply(settings.withVertical(at))));
        weight = button("", v -> pick("Graisse", ReaderSettings.weightLabels(), settings.weight,
                at -> apply(settings.withWeight(at))));
        row(vertical, weight);
        font = button("", v -> apply(settings.withFont(settings.font.next())));
        alignment = button("", v -> apply(settings.nextAlignment()));
        row(font, alignment);
        light = button("Éclairage…", v -> listener.chooseLight());
        turn = button("", v -> comfort(this.comfort.nextTurn()));
        row(light, turn);
        landscape = button("", v -> comfort(this.comfort.nextLandscape()));
        timer = button("", v -> setTimer(Comfort.nextTimer(minutes)));
        row(landscape, timer);
        back = button("‹  Retour", v -> listener.back());
        row(back, button("‹  Bibliothèque", v -> listener.close()));
        showLabels();
    }

    private void row(TextView... buttons) {
        LinearLayout row = new LinearLayout(getContext());
        for (TextView b : buttons) row.addView(b, new LinearLayout.LayoutParams(0, -2, 1f));
        column.addView(row, Ui.matchWidth());
    }

    private TextView button(String label, View.OnClickListener action) {
        TextView button = Ui.text(getContext(), label, 15, Font.MEDIUM, Palette.LABEL);
        button.setGravity(Gravity.CENTER);
        int pad = Ui.dp(getContext(), 11);
        button.setPadding(pad / 4, pad, pad / 4, pad);
        button.setSingleLine(true);
        button.setBackground(Ui.pressable(getContext()));
        button.setOnClickListener(action);
        return button;
    }

    /** A list of every step, the current one ticked. */
    private void pick(String title, String[] labels, int current, BookDialogs.Pick chosen) {
        BookDialogs.choose(getContext(), title, labels, current, chosen);
    }

    private void apply(ReaderSettings next) {
        settings = next;
        showLabels();
        listener.apply(next);
    }

    private void comfort(Comfort next) {
        comfort = next;
        showLabels();
        listener.comfort(next);
    }

    private void setTimer(int next) {
        minutes = next;
        showLabels();
        listener.timer(next);
    }

    /** Settings changed elsewhere (KOReader's top menu): the panel shows them and starts from them. */
    void sync(ReaderSettings now, Comfort comfortNow) {
        settings = now;
        comfort = comfortNow;
        showLabels();
    }

    /** The timer set elsewhere. */
    void timerSet(int next) {
        minutes = next;
        showLabels();
    }

    /** The timer rang: it is off again. */
    void timerDone() {
        minutes = 0;
        showLabels();
    }

    /** « Retour » shows only once a jump has left a page. */
    void showBack(boolean shown) {
        back.setVisibility(shown ? VISIBLE : GONE);
    }

    private void showLabels() {
        spacing.setText("Interligne : " + settings.spacingLabel());
        margins.setText("Côtés : " + settings.marginLabel());
        vertical.setText("Haut, bas : " + settings.verticalLabel());
        weight.setText("Graisse : " + settings.weightLabel());
        font.setText(settings.font.label);
        alignment.setText(settings.alignmentLabel());
        night.setText(comfort.nightLabel());
        turn.setText(comfort.turnLabel());
        landscape.setText(comfort.landscapeLabel());
        timer.setText(Comfort.timerLabel(minutes));
    }
}
