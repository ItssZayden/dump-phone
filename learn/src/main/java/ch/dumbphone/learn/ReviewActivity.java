package ch.dumbphone.learn;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import ch.dumbphone.core.journal.WeekBars;
import ch.dumbphone.core.learn.Card;
import ch.dumbphone.core.learn.CardState;
import ch.dumbphone.core.learn.Grade;
import ch.dumbphone.core.learn.LearnProgress;
import ch.dumbphone.core.learn.Schedule;
import ch.dumbphone.core.learn.Session;
import ch.dumbphone.ui.FlameView;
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
        page = Ui.column(this);
        int side = Ui.dp(this, 24);
        page.setPadding(side, Ui.dp(this, 16), side, Ui.dp(this, 20));
        setContentView(page);
        showQuestion();
    }

    private void showQuestion() {
        if (at >= queue.size()) showEnd(); else showCard(false);
    }

    private CardState stateOf(Card card) {
        CardState kept = states.get(card.front);
        return kept == null ? CardState.NEW : kept;
    }

    /** The question alone, then with its answer under it. */
    private void showCard(boolean answered) {
        Card card = queue.get(at);
        page.removeAllViews();
        page.addView(Ui.text(this, (at + 1) + " / " + queue.size(), 13, Font.MEDIUM, Palette.SECONDARY));
        LinearLayout sides = Ui.column(this);
        sides.setGravity(Gravity.CENTER);
        sides.addView(side(card.front, 28, Palette.LABEL));
        if (answered) sides.addView(side(card.back, 22, Palette.ACCENT));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(sides);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        page.addView(answered ? grades(card) : Ui.actionButton(this, "Montrer la réponse", v -> showCard(true)), Ui.matchWidth());
    }

    private TextView side(String text, float size, int color) {
        TextView side = Ui.text(this, text, size, Font.LIGHT, color);
        side.setGravity(Gravity.CENTER);
        side.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 16));
        return side;
    }

    /** One button per answer, each with the wait it gives the card, on two rows of two. */
    private View grades(final Card card) {
        LinearLayout rows = Ui.column(this);
        LinearLayout[] row = {new LinearLayout(this), new LinearLayout(this)};
        for (final Grade grade : Grade.values()) row[grade.ordinal() / 2].addView(gradeButton(card, grade), half());
        rows.addView(row[0], Ui.matchWidth());
        rows.addView(row[1], Ui.matchWidth());
        return rows;
    }

    private View gradeButton(final Card card, final Grade grade) {
        return Ui.actionButton(this, grade.label + "  ·  " + Schedule.wait(stateOf(card), grade), v -> answer(card, grade));
    }

    private LinearLayout.LayoutParams half() {
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(0, -2, 1f);
        int gap = Ui.dp(this, 4);
        place.setMargins(gap, gap, gap, gap);
        return place;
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

    private void showEnd() {
        page.removeAllViews();
        LinearLayout middle = Ui.column(this);
        middle.setGravity(Gravity.CENTER);
        FlameView flame = new FlameView(this);
        flame.setLit(progress.lit(today));
        middle.addView(flame, new LinearLayout.LayoutParams(Ui.dp(this, 60), Ui.dp(this, 72)));
        middle.addView(side(WeekBars.counted(progress.streak(today), "Pas encore de série", "1 jour", " jours"), 28, Palette.LABEL));
        TextView earned = Ui.text(this, "+" + (progress.points - pointsAtStart) + " points  ·  "
                + progress.goalLabel(today, goal), 15, Font.MEDIUM, Palette.SECONDARY);
        earned.setGravity(Gravity.CENTER);
        middle.addView(earned, Ui.matchWidth());
        page.addView(middle, new LinearLayout.LayoutParams(-1, 0, 1f));
        page.addView(Ui.actionButton(this, "Terminer", v -> finish()), Ui.matchWidth());
    }
}
