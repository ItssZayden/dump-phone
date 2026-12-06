package ch.dumbphone.core.learn;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * How a language learnt is said, written for a French reader: Romanian "cinci" is said "tchinntch'". The sounds
 * come from rules applied in order to each word; a rule writes in capitals, which later rules do not read again.
 * A rule may also say what a French reader would wrongly say without it: a wrong reading, to choose against.
 */
public final class Pronunciation {
    /** One line of the guide: letters, how they are said, and a word that has them. */
    public static final class Sound {
        public final String letters;
        public final String how;
        public final String example;
        /** The example as it is said. */
        public final String said;

        Sound(String letters, String how, String example, String said) {
            this.letters = letters;
            this.how = how;
            this.example = example;
            this.said = said;
        }
    }

    private static final class Rule {
        final Pattern pattern;
        final String replacement;
        /** What a French reader says instead; null when the rule is only a way of writing. */
        final String naive;

        Rule(String pattern, String replacement, String naive) {
            this.pattern = Pattern.compile(pattern);
            this.replacement = replacement;
            this.naive = naive;
        }
    }

    private static final String VOWEL = "[aeiouăâîAEIOUÉĂÂÎ]";
    private static final String RAW_VOWEL = "[aeiouăâî]";
    private static final String POLYSYLLABLE = "^(?=.*" + VOWEL + ".*";
    private static final Pattern LETTERS = Pattern.compile("[\\p{L}]+");

    public static final Pronunciation ROMANIAN = new Pronunciation(Arrays.asList(
            new Rule("(?<=" + RAW_VOWEL + ")s(?=" + RAW_VOWEL + "|$)", "SS", null),
            new Rule("(?<=" + RAW_VOWEL + ")([nm])(?=[^aeiouăâî]|$)", "$1$1", null),
            new Rule("^e(?=a$)", "I", "É"),
            new Rule("^e(?=(ste|u|l|i|le|ști|ra|ram|rai|rau|rați)?$)", "IÉ", "É"),
            new Rule("ch(?=[ei])", "K", "CH"),
            new Rule("gh(?=[ei])", "GU", null),
            new Rule(POLYSYLLABLE + "ci$)(.*)ci$", "$1TCH'", "$1TCHI"),
            new Rule(POLYSYLLABLE + "gi$)(.*)gi$", "$1DJ'", "$1DJI"),
            new Rule(POLYSYLLABLE + "[^aeiouăâîAEIOUÉĂÂÎ]i$)(.*)i$", "$1'", "$1I"),
            new Rule("ci(?=[aăâou])", "TCH", null),
            new Rule("gi(?=[aăâou])", "DJ", null),
            new Rule("c(?=[ei])", "TCH", "S"),
            new Rule("g(?=[ei])", "DJ", "J"),
            new Rule("(?<=TCH|DJ)e(?=[aăâou])", "", null),
            new Rule("e(?=a)", "I", "É"),
            new Rule("oa", "WA", "OA"),
            new Rule("(?<=[ao])i", "Ï", "I"),
            new Rule("c", "K", null),
            new Rule("x", "KS", null),
            new Rule("ș", "CH", "S"),
            new Rule("ț", "TS", "T"),
            new Rule("ă", "EU", "A"),
            new Rule("[âî]", "Î", "I"),
            new Rule("u", "OU", "U"),
            new Rule("e", "É", null)),
            new String[][] {
                    {"ă", "Un « eu » bref, comme le e de « le ». Noté eu.", "casă"},
                    {"â  î", "Un son sans équivalent : dites « ou » en souriant. Noté î.", "mâine"},
                    {"ș", "« ch », comme dans chat.", "și"},
                    {"ț", "« ts », comme dans tsar.", "față"},
                    {"c + e, i", "« tch », comme dans tchèque.", "cine"},
                    {"g + e, i", "« dj », comme dans djinn.", "merge"},
                    {"ch, gh + e, i", "Le h les garde durs : « k » et « gu ».", "ochi"},
                    {"ci, gi + a, o, u", "Le i ne se dit pas : « tch », « dj » seuls.", "ciorbă"},
                    {"c, g ailleurs", "Toujours durs : « k » et « g ».", "copil"},
                    {"e", "« é ». Au début de este, eu, el, ea : « ié ».", "este"},
                    {"u", "« ou ».", "nu"},
                    {"oa", "« wa », comme dans moi.", "foarte"},
                    {"ea", "« ia ».", "dimineața"},
                    {"i final", "Après une consonne, à peine soufflé. Noté '.", "lupi"},
                    {"s", "Toujours « ss », jamais « z ».", "casa"},
                    {"n, m", "Toujours dits, jamais nasaux. Noté nn, mm.", "sunt"},
                    {"r", "Roulé, comme en italien.", "rău"},
                    {"h", "Toujours soufflé, comme en anglais.", "hartă"}});

    private final List<Rule> rules;
    /** The sounds of the language, the most surprising first. */
    public final List<Sound> guide;

    private Pronunciation(List<Rule> rules, String[][] guide) {
        this.rules = rules;
        List<Sound> sounds = new ArrayList<>();
        for (String[] line : guide) sounds.add(new Sound(line[0], line[1], line[2], respell(line[2])));
        this.guide = Collections.unmodifiableList(sounds);
    }

    /** The pronunciation of a course, by its name; null when there is none. */
    public static Pronunciation of(String course) {
        return "Roumain".equals(course) ? ROMANIAN : null;
    }

    /** The text as it is said, in small letters; spaces and punctuation stay. */
    public String respell(String text) {
        return said(text, -1);
    }

    /** What a French reader might say instead, one rule read the French way each time; never the right one twice. */
    public List<String> wrongReadings(String word) {
        String right = respell(word);
        List<String> wrong = new ArrayList<>();
        for (int i = 0; i < rules.size(); i++) addWrong(wrong, right, i, word);
        return wrong;
    }

    private void addWrong(List<String> wrong, String right, int rule, String word) {
        if (rules.get(rule).naive == null) return;
        String reading = said(word, rule);
        if (!reading.equals(right) && !wrong.contains(reading)) wrong.add(reading);
    }

    /** Each word of the text through the rules; rule {@code naiveAt} read the French way. */
    private String said(String text, int naiveAt) {
        Matcher word = LETTERS.matcher(Spelling.canonical(text.toLowerCase(Locale.ROOT)));
        StringBuffer out = new StringBuffer();
        while (word.find()) word.appendReplacement(out, Matcher.quoteReplacement(sayWord(word.group(), naiveAt)));
        word.appendTail(out);
        return out.toString();
    }

    private String sayWord(String word, int naiveAt) {
        String said = word;
        for (int i = 0; i < rules.size(); i++) said = apply(rules.get(i), said, i == naiveAt);
        return said.toLowerCase(Locale.ROOT);
    }

    private static String apply(Rule rule, String word, boolean naive) {
        return rule.pattern.matcher(word).replaceAll(naive ? rule.naive : rule.replacement);
    }
}
