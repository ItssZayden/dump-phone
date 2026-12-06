package ch.dumbphone.core.reader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.Test;

public class KeptPrefsTest {
    private static Map<String, Object> sample() {
        Map<String, Object> all = new LinkedHashMap<>();
        all.put("settings", "NOTO_SERIF 6 3 4 5 0 1");
        all.put("status", 2);
        all.put("read:Livre.epub", 0.25f);
        all.put("opened:Livre.epub", 1_796_549_249_198L);
        all.put("swipe", true);
        all.put("mode:manga:Série", "SCROLL");
        return all;
    }

    @Test public void everyKindOfValueComesBackTheSame() {
        Map<String, Object> back = KeptPrefs.parse(KeptPrefs.format(sample()));
        assertEquals(sample(), back);
        assertEquals(Integer.class, back.get("status").getClass());
        assertEquals(Long.class, back.get("opened:Livre.epub").getClass());
        assertEquals(Float.class, back.get("read:Livre.epub").getClass());
        assertEquals(Boolean.class, back.get("swipe").getClass());
    }

    @Test public void oneLinePerValueSortedByName() {
        Map<String, Object> two = new LinkedHashMap<>();
        two.put("b", "deux");
        two.put("a", 1);
        assertEquals("i\ta\t1\ns\tb\tdeux\n", KeptPrefs.format(two));
    }

    @Test public void tabsLineEndsAndBackslashesInsideTextSurvive() {
        Map<String, Object> notes = Collections.<String, Object>singletonMap("notes:a\tb.epub", "un\ttab\nune ligne\\fin\r");
        String text = KeptPrefs.format(notes);
        assertEquals(1, text.split("\n").length);
        assertEquals(notes, KeptPrefs.parse(text));
    }

    @Test public void anEmptyTextComesBackEmpty() {
        Map<String, Object> empty = Collections.<String, Object>singletonMap("note", "");
        assertEquals(empty, KeptPrefs.parse(KeptPrefs.format(empty)));
    }

    @Test public void aBackslashAtTheEndOfALineIsKeptAsItIs() {
        assertEquals(Collections.<String, Object>singletonMap("k", "fin\\"), KeptPrefs.parse("s\tk\tfin\\\n"));
    }

    @Test public void setsOfTextsComeBackTheSameEvenWithLineEndsInside() {
        Map<String, Object> sets = new LinkedHashMap<>();
        sets.put("hidden", new HashSet<>(Arrays.asList("com.a", "com.b\nsuite", "c\\d")));
        sets.put("none", Collections.emptySet());
        sets.put("blank", Collections.singleton(""));
        String text = KeptPrefs.format(sets);
        assertEquals(3, text.split("\n").length);
        assertEquals(sets, KeptPrefs.parse(text));
        assertEquals("e\tone\tseul\\n\n",KeptPrefs.format(Collections.<String, Object>singletonMap("one", Collections.singleton("seul"))));
    }

    @Test public void valuesOfOtherKindsAreLeftOut() {
        Map<String, Object> odd = new LinkedHashMap<>();
        odd.put("set", Collections.singleton(1));
        odd.put("list", Collections.singletonList("x"));
        odd.put("ok", "oui");
        assertEquals("s\tok\toui\n", KeptPrefs.format(odd));
    }

    @Test public void unreadableLinesAreLeftOut() {
        Map<String, Object> back = KeptPrefs.parse("i\tn\tx\nz\tk\tv\ns\tsans valeur\n\nb\tok\ttrue\nl\tlong\t9\nf\tf\t?\n");
        Map<String, Object> wanted = new LinkedHashMap<>();
        wanted.put("ok", true);
        wanted.put("long", 9L);
        assertEquals(wanted, back);
        assertTrue(KeptPrefs.parse("").isEmpty());
    }
}
