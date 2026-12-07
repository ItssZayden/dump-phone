package ch.dumbphone.learn;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import ch.dumbphone.core.learn.Choice;
import ch.dumbphone.core.learn.LearnProgress;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Multiple choice on a deck: a question and four answers to pick from. A right answer counts for the day; a wrong
 * one shows the right answer and comes back at the end. It does not change when the cards come back.
 */
public class QuizActivity extends ThemedActivity {
    static final String EXTRA_DECK = "deck";

    private List<Choice> queue;
    private int at;
    private LearnProgress progress;
    private int pointsAtStart;
    private LinearLayout page;

    static void open(Context context, File deck) {
        context.startActivity(new Intent(context, QuizActivity.class).putExtra(EXTRA_DECK, deck.getPath()));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        File deck = new File(getIntent().getStringExtra(EXTRA_DECK));
        queue = new ArrayList<>(Choice.quiz(LearnStore.cards(deck), new Random()));
        progress = LearnStore.progress();
        pointsAtStart = progress.points;
        page = Screen.page(this);
        ask();
    }

    private void ask() {
        if (at >= queue.size()) SessionEnd.show(this, page, progress, pointsAtStart); else showChoice(queue.get(at));
    }

    /** The question, then one button per answer. */
    private void showChoice(Choice choice) {
        LinearLayout options = Ui.column(this);
        for (String option : choice.options) options.addView(option(choice, option), spaced());
        Screen.fill(this, page, (at + 1) + " / " + queue.size() + "  ·  Choix multiple",
                Screen.column(this, Screen.big(this, choice.card.front, Palette.LABEL)), options);
    }

    private View option(final Choice choice, final String option) {
        return Ui.actionButton(this, option, v -> answer(choice, option));
    }

    private LinearLayout.LayoutParams spaced() {
        LinearLayout.LayoutParams place = Ui.matchWidth();
        place.setMargins(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        return place;
    }

    private void answer(Choice choice, String option) {
        if (choice.isRight(option)) progress = LearnStore.knew(progress); else queue.add(choice);
        verdict(choice.isRight(option) ? "Juste" : "Pas tout à fait", choice);
    }

    /** The question with its right answer, whatever was picked. */
    private void verdict(String word, Choice choice) {
        at++;
        Screen.fill(this, page, word, Screen.column(this, Screen.big(this, choice.card.front, Palette.SECONDARY),
                Screen.big(this, choice.card.back, Palette.ACCENT)), Ui.primaryButton(this, "Continuer", v -> ask()));
    }
}
