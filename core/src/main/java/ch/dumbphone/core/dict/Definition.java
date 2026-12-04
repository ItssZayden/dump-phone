package ch.dumbphone.core.dict;

/** One dictionary's entry for a word: its headword and its text, in HTML. */
public final class Definition {
    public final String dictionary;
    public final String word;
    public final String html;

    Definition(String dictionary, String word, String html) {
        this.dictionary = dictionary;
        this.word = word;
        this.html = html;
    }
}
