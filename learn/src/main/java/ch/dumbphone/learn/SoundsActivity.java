package ch.dumbphone.learn;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import ch.dumbphone.core.learn.Pronunciation;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;

/**
 * The pronunciation of a language course, opened from Apprendre: each sound with its letters, how to say it, and a
 * word that has it, written as it is said. The lessons write every sentence the same way.
 */
public class SoundsActivity extends ThemedActivity {
    static final String EXTRA_COURSE = "course";

    static void open(Context context, String course) {
        context.startActivity(new Intent(context, SoundsActivity.class).putExtra(EXTRA_COURSE, course));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        String course = getIntent().getStringExtra(EXTRA_COURSE);
        LinearLayout page = Ui.scrollingPage(this);
        page.addView(Ui.largeTitle(this, "Prononciation"));
        page.addView(Ui.text(this, course + " : les sons écrits pour un lecteur français. L'accent tonique n'a pas de "
                + "règle fixe : écoutez-le.", 15, Font.REGULAR, Palette.SECONDARY));
        page.addView(Ui.gap(this, 14));
        for (Pronunciation.Sound sound : Pronunciation.of(course).guide) addSound(page, sound);
    }

    private void addSound(LinearLayout page, Pronunciation.Sound sound) {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.card(this));
        int pad = Ui.dp(this, 16);
        card.setPadding(pad, pad, pad, pad);
        card.addView(Ui.text(this, sound.letters, 22, Font.BOLD, Palette.LABEL));
        card.addView(Ui.gap(this, 4));
        card.addView(Ui.text(this, sound.how, 15, Font.REGULAR, Palette.LABEL));
        card.addView(Ui.gap(this, 6));
        card.addView(Ui.text(this, sound.example + "  →  [ " + sound.said + " ]", 15, Font.MEDIUM, Palette.ACCENT));
        page.addView(card, Ui.matchWidth());
        page.addView(Ui.gap(this, 10));
    }
}
