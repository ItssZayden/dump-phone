package ch.dumbphone.learn;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import ch.dumbphone.core.learn.Card;
import ch.dumbphone.core.learn.CardState;
import ch.dumbphone.core.learn.Grade;
import ch.dumbphone.core.learn.LearnProgress;
import ch.dumbphone.core.learn.Schedule;
import ch.dumbphone.core.learn.Session;
import ch.dumbphone.core.theme.Tint;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import java.io.File;
import java.util.List;
import java.util.Map;

/**
 * Goes through today's cards of a deck: the question, then (on a tap) the answer and four buttons that say how
 * well it was known and when the card comes back. A forgotten card comes back at the end of the session.
 */
public class ReviewActivity extends ThemedActivity {
    static final String EXTRA_DECK = "deck";
    /** Each answer's colour, from forgotten (red) to easy (green). */
    private static final int[] HUES = {0xFFC0392B, 0xFFD4881E, 0xFF8E4BDB, 0xFF2E8B57};

    private File deck;
    private Map<String, CardState> states;
    private List<Card> queue;
    private LearnProgress progress;
    private long today;
    private int goal;
    private int at;
    private int pointsAtStart;
    private LinearLayout page;

    static void open(Context context, File deck) {
        context.startActivity(new Intent(context, ReviewActivity.class).putExtra(EXTRA_DECK, deck.getPath()));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        deck = new File(getIntent().getStringExtra(EXTRA_DECK));
        today = LearnStore.today();
        goal = LearnStore.goal();
        states = LearnStore.states(deck);
        queue = Session.today(LearnStore.cards(deck), states, today, LearnStore.NEW_A_DAY);
        progress = LearnStore.progress();
        pointsAtStart = progress.points;
        page = Screen.page(this);
        showQuestion();
    }

    private void showQuestion() {
        if (at >= queue.size()) SessionEnd.show(this, page, progress, pointsAtStart); else showCard(false);
    }

    private CardState stateOf(Card card) {
        CardState kept = states.get(card.front);
        return kept == null ? CardState.NEW : kept;
    }

    /** The question alone on a framed card, then with its answer under a short line. */
    private void showCard(boolean answered) {
        Card card = queue.get(at);
        page.removeAllViews();
        page.addView(Screen.progressTop(this, at, queue.size()), Ui.matchWidth());
        page.addView(Ui.gap(this, 12));
        LinearLayout sides = Ui.column(this);
        sides.setGravity(Gravity.CENTER);
        sides.addView(centred(LearnStore.name(deck), 12, Font.REGULAR, Palette.SECONDARY), Ui.matchWidth());
        sides.addView(Screen.big(this, card.front, Palette.LABEL));
        if (answered) showBack(sides, card.back);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(framed());
        scroll.addView(sides);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        page.addView(Ui.gap(this, 12));
        page.addView(answered ? grades(card) : Ui.primaryButton(this, "Montrer la réponse", v -> showCard(true)), Ui.matchWidth());
    }

    private void showBack(LinearLayout sides, String back) {
        View line = new View(this);
        line.setBackgroundColor(Palette.TERTIARY);
        sides.addView(line, new LinearLayout.LayoutParams(Ui.dp(this, 60), Ui.dp(this, 1)));
        sides.addView(SessionEnd.centred(this, back, 20, Font.REGULAR, Palette.DEEP_ACCENT));
    }

    /** A card the colour of the page, drawn by a thin border. */
    private GradientDrawable framed() {
        GradientDrawable frame = new GradientDrawable();
        frame.setColor(Palette.BACKGROUND);
        frame.setCornerRadius(Ui.dp(this, 22));
        frame.setStroke(Ui.dp(this, 1), Palette.TERTIARY);
        return frame;
    }

    private TextView centred(String text, float sp, Font font, int color) {
        TextView view = Ui.text(this, text, sp, font, color);
        view.setGravity(Gravity.CENTER);
        return view;
    }

    /** One button per answer, in its own colour, with the wait it gives the card; four in a row. */
    private View grades(final Card card) {
        View[] buttons = new View[Grade.values().length];
        for (Grade grade : Grade.values()) buttons[grade.ordinal()] = gradeButton(card, grade);
        return Ui.row(this, buttons);
    }

    private View gradeButton(final Card card, final Grade grade) {
        int hue = HUES[grade.ordinal()];
        LinearLayout button = Ui.column(this);
        button.setGravity(Gravity.CENTER);
        button.setMinimumHeight(Ui.dp(this, 60));
        button.setBackground(Ui.rounded(Tint.mix(Palette.BACKGROUND, hue, 0.2), Ui.dp(this, 14)));
        int ink = Tint.mix(hue, Palette.LABEL, 0.3);
        button.addView(centred(grade.label, 14, Font.BOLD, ink), Ui.matchWidth());
        button.addView(Ui.gap(this, 2));
        button.addView(centred(Schedule.wait(stateOf(card), grade), 11, Font.REGULAR, ink), Ui.matchWidth());
        button.setOnClickListener(v -> answer(card, grade));
        return button;
    }

    /** Each answer is saved at once, so leaving in the middle loses nothing. */
    private void answer(Card card, Grade grade) {
        states.put(card.front, Schedule.next(stateOf(card), grade, today));
        LearnStore.saveStates(deck, states);
        progress = progress.answered(today, grade, goal);
        LearnStore.saveProgress(progress);
        if (grade == Grade.AGAIN) queue.add(card);
        at++;
        showQuestion();
    }

}
