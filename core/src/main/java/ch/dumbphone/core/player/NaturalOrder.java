package ch.dumbphone.core.player;

import java.util.Comparator;

/** Orders file names the way people count: "ch_2" before "ch_10". */
public final class NaturalOrder implements Comparator<String> {
    public static final NaturalOrder INSTANCE = new NaturalOrder();

    private NaturalOrder() {}

    @Override public int compare(String a, String b) {
        int i = 0, j = 0;
        while (i < a.length() && j < b.length()) {
            char ca = a.charAt(i), cb = b.charAt(j);
            if (Character.isDigit(ca) && Character.isDigit(cb)) {
                int endA = digitsEnd(a, i), endB = digitsEnd(b, j);
                int byValue = compareNumbers(a.substring(i, endA), b.substring(j, endB));
                if (byValue != 0) return byValue;
                i = endA;
                j = endB;
            } else {
                int byChar = Character.compare(Character.toLowerCase(ca), Character.toLowerCase(cb));
                if (byChar != 0) return byChar;
                i++;
                j++;
            }
        }
        return Integer.compare(a.length() - i, b.length() - j);
    }

    private static int digitsEnd(String s, int from) {
        int end = from;
        while (end < s.length() && Character.isDigit(s.charAt(end))) end++;
        return end;
    }

    private static int compareNumbers(String x, String y) {
        String a = stripZeros(x), b = stripZeros(y);
        if (a.length() != b.length()) return Integer.compare(a.length(), b.length());
        return a.compareTo(b);
    }

    /** "007" and "7" are the same number; all-zero runs become empty, which still compares equal. */
    private static String stripZeros(String digits) {
        int k = 0;
        while (k < digits.length() && digits.charAt(k) == '0') k++;
        return digits.substring(k);
    }
}
