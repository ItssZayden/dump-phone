package ch.dumbphone.learn;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.learn.LearnProgress;
import ch.dumbphone.core.learn.Match;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import java.io.File;
import java.util.Random;

/**
 * Matching on a deck: questions on the left, answers on the right, both shuffled. A tap on a question, then on its
 * answer, takes the pair away and counts for the day; a wrong answer counts as an error. It ends when all are paired.
 */
public class MatchActivity extends ThemedActivity {
    static final String EXTRA_DECK = "deck";

    private Match match;
    private TextView chosen;
    private int found;
    private int errors;
    private LearnProgress progress;
    private int pointsAtStart;
    private LinearLayout page;
    private TextView caption;

    static void open(Context context, File deck) {
        context.startActivity(new Intent(context, MatchActivity.class).putExtra(EXTRA_DECK, deck.getPath()));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        File deck = new File(getIntent().getStringExtra(EXTRA_DECK));
        match = Match.of(LearnStore.cards(deck), new Random());
        progress = LearnStore.progress();
        pointsAtStart = progress.points;
        page = Screen.page(this);
        Screen.fill(this, page, "", board(), Ui.gap(this, 1));
        caption = (TextView) page.getChildAt(0);
        sayErrors();
    }

    /** Two columns of tiles, side by side. */
    private View board() {
        LinearLayout board = new LinearLayout(this);
        board.addView(side(match.fronts, true), new LinearLayout.LayoutParams(0, -2, 1f));
        board.addView(side(match.backs, false), new LinearLayout.LayoutParams(0, -2, 1f));
        return board;
    }

    private View side(Iterable<String> texts, boolean questions) {
        LinearLayout column = Ui.column(this);
        for (String text : texts) column.addView(tile(text, questions), spaced());
        return column;
    }

    private TextView tile(String text, final boolean question) {
        final TextView tile = Ui.text(this, text, 16, Font.REGULAR, Palette.LABEL);
        tile.setGravity(Gravity.CENTER);
        tile.setMinHeight(Ui.dp(this, 64));
        int pad = Ui.dp(this, 8);
        tile.setPadding(pad, pad, pad, pad);
        tile.setBackground(Ui.card(this));
        tile.setOnClickListener(v -> tapped(tile, question));
        return tile;
    }

    private LinearLayout.LayoutParams spaced() {
        LinearLayout.LayoutParams place = Ui.matchWidth();
        int gap = Ui.dp(this, 4);
        place.setMargins(gap, gap, gap, gap);
        return place;
    }

    /** A question is chosen (another one replaces it); an answer is tried against the question chosen. */
    private void tapped(TextView tile, boolean question) {
        if (question) choose(tile); else if (chosen != null) tryAnswer(tile);
    }

    private void choose(TextView tile) {
        if (chosen != null) mark(chosen, false);
        chosen = tile;
        mark(tile, true);
    }

    private void mark(TextView tile, boolean on) {
        tile.setTextColor(on ? Palette.ACCENT : Palette.LABEL);
        tile.setBackground(on ? Ui.rounded(Palette.CARD_PRESSED, Ui.dp(this, 14)) : Ui.card(this));
    }

    private void tryAnswer(TextView answer) {
        if (match.goes(text(chosen), text(answer))) pair(answer); else miss();
    }

    private static String text(TextView tile) {
        return tile.getText().toString();
    }

    private void pair(TextView answer) {
        chosen.setVisibility(View.INVISIBLE);
        answer.setVisibility(View.INVISIBLE);
        chosen = null;
        found++;
        progress = LearnStore.knew(progress);
        if (found == match.fronts.size()) SessionEnd.show(this, page, progress, pointsAtStart);
    }

    private void miss() {
        errors++;
        mark(chosen, false);
        chosen = null;
        sayErrors();
    }

    private void sayErrors() {
        caption.setText("Associer  ·  " + (errors == 0 ? "une question, puis sa réponse" : errorsText()));
    }

    private String errorsText() {
        return errors == 1 ? "1 erreur" : errors + " erreurs";
    }
}
