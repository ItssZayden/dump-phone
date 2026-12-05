package ch.dumbphone.sumiflow;

import android.content.Context;
import android.os.Environment;
import android.widget.Toast;
import ch.dumbphone.core.dict.Definition;
import ch.dumbphone.core.dict.NewWord;
import ch.dumbphone.core.dict.Wikipedia;
import ch.dumbphone.core.learn.Card;
import ch.dumbphone.core.learn.DeckFiles;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Streams;
import java.io.File;
import java.io.IOException;
import java.util.List;
import org.json.JSONException;
import org.json.JSONObject;

/** What a word looked up can become: a card in a deck of Apprendre, or the summary of its Wikipédia page. */
final class WordActions {
    private WordActions() {}

    static void offer(Context context, String word, List<Definition> found) {
        BookDialogs.menu(context, new String[] {"Ajouter au vocabulaire", "Wikipédia"},
                () -> keep(context, word, found), () -> wikipedia(context, word));
    }

    private static void keep(Context context, String word, List<Definition> found) {
        Card card = NewWord.card(word, found);
        if (card == null) toast(context, "Pas de définition à garder pour « " + word.trim() + " »");
        else chooseDeck(context, card);
    }

    private static void chooseDeck(Context context, Card card) {
        List<String> decks = NewWord.decks(DeckFiles.names(folder()));
        BookDialogs.choose(context, "Ajouter « " + card.front + " » à", decks.toArray(new String[0]), -1,
                at -> add(context, decks.get(at), card));
    }

    private static void add(Context context, String deck, Card card) {
        File file = DeckFiles.find(folder(), deck);
        String text = NewWord.withCard(Streams.text(file), card);
        if (text == null) {
            toast(context, "« " + card.front + " » est déjà dans « " + deck + " »");
        } else {
            SumiFiles.replace(file, text);
            toast(context, "« " + card.front + " » ajouté à « " + deck + " »");
        }
    }

    private static File folder() {
        return new File(Environment.getExternalStorageDirectory(), DeckFiles.FOLDER);
    }

    /** The summary of the word's Wikipédia page, in a dialog. */
    static void wikipedia(Context context, String word) {
        toast(context, "Wikipédia…");
        Async.load(() -> summary(word), text -> BookDialogs.text(context, word.trim(), text));
    }

    private static String summary(String word) {
        try {
            return Wikipedia.text(new JSONObject(Online.text(Wikipedia.summaryUrl(word))).optString("extract"));
        } catch (IOException | JSONException e) {
            return Wikipedia.UNREACHABLE;
        }
    }

    private static void toast(Context context, String text) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show();
    }
}
