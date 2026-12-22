package search;

import stats.Words;

/** Given code (do not change): finds where a clean word is written inside one line (for the window). */
public final class Spans {

    private Spans() {
    }

    private static boolean inWord(char c) {
        return Words.isWordChar(c) || Words.isJoiner(c);
    }

    /**
     * The places of `word` in the line as pairs {start, end, start, end, ...} of columns
     * (end is one past the last character). "Don't" is found when the word is dont.
     */
    public static int[] find(String line, String word) {
        int[] out = new int[8];
        int k = 0, i = 0, n = line.length();
        while (i < n) {
            if (!inWord(line.charAt(i))) {
                i++;
                continue;
            }
            int from = i;
            StringBuilder clean = new StringBuilder();
            while (i < n && inWord(line.charAt(i))) {
                char c = line.charAt(i++);
                if (Words.isWordChar(c)) clean.append(Character.toLowerCase(c));
            }
            if (clean.toString().equals(word)) {
                if (k + 2 > out.length) out = java.util.Arrays.copyOf(out, 2 * out.length);
                out[k++] = from;
                out[k++] = i;
            }
        }
        return java.util.Arrays.copyOf(out, k);
    }
}
