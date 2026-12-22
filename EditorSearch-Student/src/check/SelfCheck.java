package check;

import search.FastWordMap;
import search.Hit;
import search.Line;
import search.LiveWordIndex;
import search.WordIndex;
import search.WordMap;
import stats.Words;

import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.IntConsumer;

/**
 * Self-check for the assignment. Run it (Run > "Self Check") and read the report.
 *   [PASS]  the test passed
 *   [FAIL]  the test failed; the reason is printed
 *   [TODO]  a method used by the test still throws UnsupportedOperationException
 *
 * It tests only the two classes of this assignment (search.FastWordMap and
 * search.LiveWordIndex); the classes of the earlier assignments are not needed.
 *
 * The tests of part D use 200 000 words and texts of 200 000 and 600 000 lines. A test that needs much
 * more time than its limit is stopped early, so the whole check always ends.
 */
public class SelfCheck {

    private interface Test {
        void run() throws Exception;
    }

    private static final String[] TITLES = {
        "Part A  a value for every word", "Part B  counting and places", "Part C  after editing", "Part D  speed"};
    private static final int[] passed = new int[TITLES.length];
    private static final int[] total = new int[TITLES.length];
    private static int part;

    public static void main(String[] args) {
        partMap();
        partIndex();
        partEditing();
        partSpeed();
        System.out.println();
        System.out.println("================ summary ================");
        for (int k = 0; k < TITLES.length; k++) {
            System.out.printf("%-32s %2d / %2d%n", TITLES[k], passed[k], total[k]);
        }
    }

    // ================================================================ small tools

    /** A line of the test text: the test keeps its number right, as the editor does. */
    private static final class L implements Line {
        int n;

        @Override
        public int number() {
            return n;
        }

        @Override
        public String toString() {
            return "line " + (n + 1);
        }
    }

    /** A text and its index. Every change of the text is reported with lineChanged(). */
    private static final class Doc {
        final WordIndex index = new LiveWordIndex();
        final List<L> lines = new ArrayList<>();
        final List<String> texts = new ArrayList<>();

        Doc(String... text) {
            for (String t : text) insert(lines.size(), t);
        }

        private void renumber(int from) {
            for (int i = from; i < lines.size(); i++) lines.get(i).n = i;
        }

        /** A new line before line `at` (at = number of lines: at the end). */
        void insert(int at, String text) {
            L l = new L();
            lines.add(at, l);
            texts.add(at, text);
            renumber(at);
            index.lineChanged(l, "", text);
        }

        void set(int i, String text) {
            String before = texts.set(i, text);
            index.lineChanged(lines.get(i), before, text);
        }

        void delete(int i) {
            index.lineChanged(lines.get(i), texts.get(i), "");
            lines.remove(i);
            texts.remove(i);
            renumber(i);
        }

        /** Enter before column col of line i. */
        void split(int i, int col) {
            String t = texts.get(i);
            L l = new L();
            lines.add(i + 1, l);
            texts.add(i + 1, t.substring(col));
            texts.set(i, t.substring(0, col));
            renumber(i + 1);
            index.lineChanged(lines.get(i), t, t.substring(0, col));
            index.lineChanged(l, "", t.substring(col));
        }

        /** Line i + 1 is joined to the end of line i. */
        void join(int i) {
            String a = texts.get(i), b = texts.get(i + 1);
            index.lineChanged(lines.get(i + 1), b, "");
            lines.remove(i + 1);
            texts.remove(i + 1);
            renumber(i + 1);
            texts.set(i, a + b);
            index.lineChanged(lines.get(i), a, a + b);
        }

        /** The rows of an iterator as text: "1x2 3" = line 1 twice, line 3 once. */
        String rows(Iterator<Hit> it) {
            StringBuilder sb = new StringBuilder();
            int guard = lines.size() + 2;
            while (it.hasNext()) {
                if (guard-- == 0) throw new AssertionError("hits() gives more rows than the text has lines");
                Hit h = it.next();
                check(h != null && h.line() != null, "hits() gave null");
                int n = h.line().number();
                check(n >= 0 && n < lines.size() && lines.get(n) == h.line(), "hits() gave a line that is not in the text any more");
                sb.append(sb.length() == 0 ? "" : " ").append(n + 1).append(h.times() == 1 ? "" : "x" + h.times());
            }
            return sb.toString();
        }

        String hits(String word) {
            return rows(index.hits(word));
        }

        /** Rows from line `from` (0 = first line) on. */
        String hitsFrom(String word, int from) {
            return rows(index.hits(word, lines.get(from)));
        }

        /** What the rows must be, found by reading the text. */
        String expected(String word, int from) {
            StringBuilder sb = new StringBuilder();
            for (int i = from; i < texts.size(); i++) {
                int times = 0;
                for (String w : Words.of(texts.get(i))) if (w.equals(word)) times++;
                if (times > 0) sb.append(sb.length() == 0 ? "" : " ").append(i + 1).append(times == 1 ? "" : "x" + times);
            }
            return sb.toString();
        }

        /** Compares everything the index says with the text. */
        void verify(String when, Random rnd) {
            Map<String, int[]> all = new TreeMap<>();          // word -> {times, lines}
            for (String t : texts) {
                Set<String> here = new HashSet<>();
                for (String w : Words.of(t)) {
                    int[] c = all.computeIfAbsent(w, k -> new int[2]);
                    c[0]++;
                    if (here.add(w)) c[1]++;
                }
            }
            eq(all.size(), index.words(), "words() " + when);
            for (Map.Entry<String, int[]> e : all.entrySet()) {
                String w = e.getKey();
                eq(e.getValue()[0], index.count(w), "count(\"" + w + "\") " + when);
                eq(e.getValue()[1], index.lineCount(w), "lineCount(\"" + w + "\") " + when);
                eq(expected(w, 0), hits(w), "hits(\"" + w + "\") " + when);
                int from = rnd.nextInt(lines.size());
                eq(expected(w, from), hitsFrom(w, from), "hits(\"" + w + "\", line " + (from + 1) + ") " + when);
            }
        }
    }

    private static final String[] EXAMPLE = {"The cat and the hat.", "A cat sat.", "", "The end, the END!"};

    // ================================================================ Part A: the map

    private static void partMap() {
        header(0);
        test("a new map is empty", () -> {
            WordMap<Integer> m = new FastWordMap<>();
            eq(0, m.size(), "size()");
            eq(null, m.get("word"), "get(\"word\")");
            eq(null, m.remove("word"), "remove(\"word\")");
            check(!m.words().hasNext(), "words() of an empty map must be empty");
        });
        test("put() and get()", () -> {
            WordMap<Integer> m = new FastWordMap<>();
            eq(null, m.put("cat", 1), "put of a new word");
            eq(null, m.put("hat", 2), "put of a new word");
            eq(null, m.put("the", 3), "put of a new word");
            eq(3, m.size(), "size()");
            eq(1, m.get("cat"), "get(\"cat\")");
            eq(2, m.get("hat"), "get(\"hat\")");
            eq(3, m.get("the"), "get(\"the\")");
            eq(null, m.get("dog"), "get of a word that was never put");
            eq(1, m.put("cat", 10), "put of a word that is there returns the old value");
            eq(10, m.get("cat"), "get(\"cat\") after the second put");
            eq(3, m.size(), "size() after replacing a value");
        });
        test("words that look alike are different words", () -> {
            WordMap<String> m = new FastWordMap<>();
            String longWord = "zzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzz";
            String[] words = {"a", "ab", "ba", "abc", "acb", "bca", "cab", "abc0", "0abc", "mp3", "3pm", "1", "10", "01",
                "stop", "pots", "tops", "spot", "opts", "post", longWord, longWord + "9", "9" + longWord};
            for (String w : words) eq(null, m.put(w, "<" + w + ">"), "put(\"" + w + "\")");
            eq(words.length, m.size(), "size()");
            for (String w : words) eq("<" + w + ">", m.get(w), "get(\"" + w + "\")");
            eq(null, m.get("abcd"), "get(\"abcd\")");
            eq(null, m.get("b"), "get(\"b\")");
            eq(null, m.get("otsp"), "get(\"otsp\")");
        });
        test("remove()", () -> {
            WordMap<Integer> m = new FastWordMap<>();
            for (int i = 0; i < 100; i++) m.put("w" + i, i);
            for (int i = 0; i < 100; i += 2) eq(i, m.remove("w" + i), "remove(\"w" + i + "\")");
            eq(50, m.size(), "size() after 50 removes");
            for (int i = 0; i < 100; i++) eq(i % 2 == 0 ? null : (Integer) i, m.get("w" + i), "get(\"w" + i + "\")");
            eq(null, m.remove("w0"), "remove of a word that was removed already");
            eq(50, m.size(), "size() after a remove that found nothing");
            eq(null, m.put("w0", 500), "a removed word is put again as a new word");
            eq(500, m.get("w0"), "get(\"w0\")");
            for (int i = 0; i < 100; i++) m.remove("w" + i);
            eq(0, m.size(), "size() after removing everything");
            check(!m.words().hasNext(), "words() must be empty after removing everything");
            eq(null, m.put("again", 1), "the empty map is used again");
            eq(1, m.get("again"), "get(\"again\")");
        });
        test("words(): every word once", () -> {
            WordMap<Integer> m = new FastWordMap<>();
            Set<String> expected = new HashSet<>();
            for (int i = 0; i < 300; i++) {
                m.put("k" + i, i);
                expected.add("k" + i);
            }
            for (int i = 0; i < 300; i += 3) {
                m.remove("k" + i);
                expected.remove("k" + i);
            }
            Iterator<String> it = m.words();
            Set<String> seen = new HashSet<>();
            while (it.hasNext()) {
                check(it.hasNext(), "hasNext() must not move the iterator");
                String w = it.next();
                check(seen.add(w), "words() gave \"" + w + "\" twice");
                check(seen.size() <= expected.size(), "words() gives more words than size()");
            }
            eq(expected, seen, "the words of words()");
            throwsEx(NoSuchElementException.class, it::next, "next() after the last word");
            Iterator<String> a = m.words(), b = m.words();
            a.next();
            a.next();
            check(b.hasNext() && b.next() != null, "two iterators must work independently");
        });
        test("wrong words and a null value are refused", () -> {
            WordMap<Integer> m = new FastWordMap<>();
            m.put("ok", 1);
            for (String bad : new String[] {null, "", "Cat", "two words", "don't", "well-known", "caf\u00e9", "a.b", " a"}) {
                String shown = bad == null ? "null" : "\"" + bad + "\"";
                throwsEx(IllegalArgumentException.class, () -> m.get(bad), "get(" + shown + ")");
                throwsEx(IllegalArgumentException.class, () -> m.put(bad, 5), "put(" + shown + ", 5)");
                throwsEx(IllegalArgumentException.class, () -> m.remove(bad), "remove(" + shown + ")");
            }
            throwsEx(IllegalArgumentException.class, () -> m.put("new", null), "put(\"new\", null)");
            throwsEx(IllegalArgumentException.class, () -> m.put("ok", null), "put(\"ok\", null)");
            eq(1, m.size(), "size() after the refused calls");
            eq(1, m.get("ok"), "get(\"ok\") after the refused calls");
            eq(null, m.get("new"), "get(\"new\") after the refused put");
        });
        test("20 000 mixed calls compared with a simple model", () -> {
            WordMap<Integer> m = new FastWordMap<>();
            Map<String, Integer> model = new HashMap<>();
            Random rnd = new Random(7);
            for (int step = 0; step < 20_000; step++) {
                String w = Integer.toString(rnd.nextInt(step < 10_000 ? 3000 : 60), 36);
                int kind = rnd.nextInt(10);
                if (kind < 5) eq(model.put(w, step), m.put(w, step), "step " + step + ": put(\"" + w + "\")");
                else if (kind < 8) eq(model.remove(w), m.remove(w), "step " + step + ": remove(\"" + w + "\")");
                else eq(model.get(w), m.get(w), "step " + step + ": get(\"" + w + "\")");
                eq(model.size(), m.size(), "step " + step + ": size()");
            }
            Set<String> seen = new HashSet<>();
            for (Iterator<String> it = m.words(); it.hasNext(); ) seen.add(it.next());
            eq(model.keySet(), seen, "words() at the end");
            for (String w : model.keySet()) eq(model.get(w), m.get(w), "get(\"" + w + "\") at the end");
        });
    }

    // ================================================================ Part B: the index

    private static void partIndex() {
        header(1);
        test("the index of an empty text", () -> {
            Doc d = new Doc("");
            eq(0, d.index.words(), "words()");
            eq(0, d.index.count("word"), "count(\"word\")");
            eq(0, d.index.lineCount("word"), "lineCount(\"word\")");
            eq("", d.hits("word"), "hits(\"word\")");
            eq("", d.hitsFrom("word", 0), "hits(\"word\", line 1)");
        });
        test("count(), lineCount() and words()", () -> {
            Doc d = new Doc(EXAMPLE);
            eq(4, d.index.count("the"), "count(\"the\")");
            eq(2, d.index.lineCount("the"), "lineCount(\"the\")");
            eq(2, d.index.count("cat"), "count(\"cat\")");
            eq(2, d.index.lineCount("cat"), "lineCount(\"cat\")");
            eq(2, d.index.count("end"), "count(\"end\")");
            eq(1, d.index.lineCount("end"), "lineCount(\"end\")");
            eq(1, d.index.count("a"), "count(\"a\")");
            eq(0, d.index.count("an"), "count(\"an\"): \"an\" is not a word of the text");
            eq(0, d.index.count("en"), "count(\"en\")");
            eq(0, d.index.lineCount("dog"), "lineCount(\"dog\")");
            eq(7, d.index.words(), "words() (different words)");
        });
        test("hits(): the lines of a word from the top to the bottom", () -> {
            Doc d = new Doc(EXAMPLE);
            eq("1x2 4x2", d.hits("the"), "hits(\"the\")");
            eq("1 2", d.hits("cat"), "hits(\"cat\")");
            eq("2", d.hits("sat"), "hits(\"sat\")");
            eq("4x2", d.hits("end"), "hits(\"end\")");
            eq("", d.hits("dog"), "hits(\"dog\")");
        });
        test("the order of the calls does not change the order of the rows", () -> {
            Doc d = new Doc();
            String[] text = {"red one", "blue", "red two", "", "red three red", "green", "red"};
            for (String t : text) {
                d.lines.add(new L());
                d.texts.add(t);
            }
            d.renumber(0);
            for (int i : new int[] {4, 0, 6, 2, 5, 1, 3}) d.index.lineChanged(d.lines.get(i), "", text[i]);
            eq("1 3 5x2 7", d.hits("red"), "hits(\"red\")");
            eq(5, d.index.count("red"), "count(\"red\")");
            eq(4, d.index.lineCount("red"), "lineCount(\"red\")");
            eq(6, d.index.words(), "words()");
        });
        test("hits(word, from): starting at a line", () -> {
            Doc d = new Doc("red one", "blue", "red two", "", "red three red", "green", "red");
            eq("1 3 5x2 7", d.hitsFrom("red", 0), "from line 1 (it has the word)");
            eq("3 5x2 7", d.hitsFrom("red", 1), "from line 2 (it does not have the word)");
            eq("3 5x2 7", d.hitsFrom("red", 2), "from line 3 (it has the word)");
            eq("5x2 7", d.hitsFrom("red", 3), "from line 4");
            eq("7", d.hitsFrom("red", 5), "from line 6");
            eq("7", d.hitsFrom("red", 6), "from line 7 (the last line)");
            eq("", d.hitsFrom("blue", 2), "a word that is only above the line");
            eq("", d.hitsFrom("nothing", 0), "a word that is not in the text");
        });
        test("the iterators of hits()", () -> {
            Doc d = new Doc("x", "x y", "y", "x");
            Iterator<Hit> a = d.index.hits("x"), b = d.index.hits("x");
            check(a.hasNext() && a.hasNext() && a.hasNext(), "hasNext() must not move the iterator");
            eq(0, a.next().line().number(), "first row");
            eq(1, a.next().line().number(), "second row");
            eq(0, b.next().line().number(), "a second iterator starts at the top");
            eq(3, a.next().line().number(), "third row");
            check(!a.hasNext(), "hasNext() after the last row");
            throwsEx(NoSuchElementException.class, a::next, "next() after the last row");
            throwsEx(NoSuchElementException.class, d.index.hits("nothing")::next, "next() of an empty result");
            eq(4, d.index.words() + d.index.count("x") - 1, "the index is not changed by reading");
        });
        test("wrong arguments are refused", () -> {
            Doc d = new Doc(EXAMPLE);
            for (String bad : new String[] {null, "", "The", "the cat", "don't"}) {
                String shown = bad == null ? "null" : "\"" + bad + "\"";
                throwsEx(IllegalArgumentException.class, () -> d.index.count(bad), "count(" + shown + ")");
                throwsEx(IllegalArgumentException.class, () -> d.index.lineCount(bad), "lineCount(" + shown + ")");
                throwsEx(IllegalArgumentException.class, () -> d.index.hits(bad), "hits(" + shown + ")");
                throwsEx(IllegalArgumentException.class, () -> d.index.hits(bad, d.lines.get(0)), "hits(" + shown + ", line)");
            }
            throwsEx(IllegalArgumentException.class, () -> d.index.hits("the", null), "hits(\"the\", null)");
            throwsEx(IllegalArgumentException.class, () -> d.index.lineChanged(null, "", "a"), "lineChanged(null, ...)");
            throwsEx(IllegalArgumentException.class, () -> d.index.lineChanged(d.lines.get(0), null, "a"), "lineChanged(line, null, ...)");
            throwsEx(IllegalArgumentException.class, () -> d.index.lineChanged(d.lines.get(0), "a", null), "lineChanged(line, ..., null)");
            d.verify("after the refused calls", new Random(1));
        });
        test("your own structures: the words are kept in a WordMap; no collection of java.util", () -> {
            new FastWordMap<Integer>().size();
            new LiveWordIndex().words();
            boolean hasMap = false;
            for (Field f : LiveWordIndex.class.getDeclaredFields()) {
                if (WordMap.class.isAssignableFrom(f.getType())) hasMap = true;
            }
            check(hasMap, "LiveWordIndex must have a field of type WordMap (or FastWordMap)");
            Set<Class<?>> seen = new HashSet<>();
            ArrayDeque<Class<?>> todo = new ArrayDeque<>();
            todo.add(FastWordMap.class);
            todo.add(LiveWordIndex.class);
            while (!todo.isEmpty()) {
                Class<?> c = todo.poll();
                if (!seen.add(c)) continue;
                for (Class<?> inner : c.getDeclaredClasses()) todo.add(inner);
                checkClassFile(c);
                for (Field f : c.getDeclaredFields()) {
                    Class<?> t = f.getType();
                    while (t.isArray()) t = t.getComponentType();
                    boolean allowed = t == Iterator.class || t == Random.class;
                    check(allowed || !t.getName().startsWith("java.util."),
                        "field " + c.getSimpleName() + "." + f.getName() + " is a " + t.getName() + ": use your own structures");
                }
            }
        });
    }

    /** Reads the compiled class: only the allowed methods of String, no ready collection of java.util. */
    private static void checkClassFile(Class<?> c) throws Exception {
        String file = c.getName().substring(c.getName().lastIndexOf('.') + 1) + ".class";
        byte[] bytes;
        try (java.io.InputStream in = c.getResourceAsStream(file)) {
            if (in == null) return;
            bytes = in.readAllBytes();
        }
        String text = new String(bytes, java.nio.charset.StandardCharsets.ISO_8859_1);
        check(!text.contains("hashCode"), c.getSimpleName() + " uses hashCode(): of String only length, charAt, isEmpty, equals and compareTo are allowed");
        String[] allowed = {"Iterator", "NoSuchElementException", "List", "Collection", "Objects", "Random", "function/"};
        for (int at = text.indexOf("java/util/"); at >= 0; at = text.indexOf("java/util/", at + 1)) {
            int end = at + 10;
            while (end < text.length() && (Character.isLetterOrDigit(text.charAt(end)) || text.charAt(end) == '/' || text.charAt(end) == '$')) end++;
            String name = text.substring(at + 10, end);
            boolean ok = false;
            for (String a : allowed) if (name.equals(a) || (a.endsWith("/") && name.startsWith(a))) ok = true;
            check(ok, c.getSimpleName() + " uses java.util." + name.replace('/', '.') + ": use your own structures");
        }
    }

    // ================================================================ Part C: editing

    private static void partEditing() {
        header(2);
        test("a word of a line changes", () -> {
            Doc d = new Doc("teh cat", "the hat", "teh end");
            d.set(0, "the cat");
            eq(2, d.index.count("the"), "count(\"the\") after teh -> the in line 1");
            eq("1 2", d.hits("the"), "hits(\"the\")");
            eq("3", d.hits("teh"), "hits(\"teh\")");
            eq(1, d.index.count("cat"), "count(\"cat\") must not change");
            eq(5, d.index.words(), "words()");
            d.set(0, "the  cat,");
            eq("1", d.hits("cat"), "only spaces and a comma were added: hits(\"cat\")");
            d.verify("after the changes", new Random(1));
        });
        test("a word that is nowhere any more is forgotten", () -> {
            Doc d = new Doc("alpha beta", "beta gamma");
            eq(3, d.index.words(), "words()");
            d.set(0, "beta");
            eq(0, d.index.count("alpha"), "count(\"alpha\") after it was deleted");
            eq(0, d.index.lineCount("alpha"), "lineCount(\"alpha\")");
            eq("", d.hits("alpha"), "hits(\"alpha\")");
            eq(2, d.index.words(), "words() after the last alpha was deleted");
            d.set(1, "beta gamma alpha alpha");
            eq(2, d.index.count("alpha"), "alpha comes back as a new word");
            eq("2x2", d.hits("alpha"), "hits(\"alpha\")");
            eq(3, d.index.words(), "words()");
        });
        test("a word that is several times in one line", () -> {
            Doc d = new Doc("no", "go go go", "no go");
            eq("2x3 3", d.hits("go"), "hits(\"go\")");
            d.set(1, "go go");
            eq("2x2 3", d.hits("go"), "after one go was deleted from line 2");
            eq(3, d.index.count("go"), "count(\"go\")");
            eq(2, d.index.lineCount("go"), "lineCount(\"go\")");
            d.set(1, "go");
            eq("2 3", d.hits("go"), "after another go was deleted");
            d.set(1, "");
            eq("3", d.hits("go"), "after the last go of line 2 was deleted");
            eq(1, d.index.lineCount("go"), "lineCount(\"go\")");
            d.set(1, "go x go x go x go");
            eq("2x4 3", d.hits("go"), "after four were typed in line 2");
            eq(5, d.index.count("go"), "count(\"go\")");
        });
        test("a new line above: the numbers of the lines below change", () -> {
            Doc d = new Doc("one fish", "two fish", "red fish");
            eq("1 2 3", d.hits("fish"), "hits(\"fish\")");
            d.insert(0, "a title");
            eq("2 3 4", d.hits("fish"), "after a new first line");
            d.insert(2, "no word here");
            eq("2 4 5", d.hits("fish"), "after a new line 3");
            d.insert(2, "a fish in the middle");
            eq("2 3 5 6", d.hits("fish"), "after a new line 3 that has the word");
            d.insert(6, "last fish");
            eq("2 3 5 6 7", d.hits("fish"), "after a new last line");
            eq("5 6 7", d.hitsFrom("fish", 3), "hits(\"fish\", line 4)");
            eq(5, d.index.count("fish"), "count(\"fish\")");
            d.verify("after the new lines", new Random(2));
        });
        test("a deleted line: the lines below move up", () -> {
            Doc d = new Doc("a fish", "b", "c fish", "d", "e fish fish", "f fish");
            d.delete(1);
            eq("1 2 4x2 5", d.hits("fish"), "after line 2 (without the word) was deleted");
            d.delete(1);
            eq("1 3x2 4", d.hits("fish"), "after a line with the word was deleted");
            eq(4, d.index.count("fish"), "count(\"fish\")");
            eq(0, d.index.count("c"), "count(\"c\"): its only line was deleted");
            d.delete(0);
            eq("2x2 3", d.hits("fish"), "after the first line was deleted");
            d.delete(2);
            eq("2x2", d.hits("fish"), "after the last line was deleted");
            eq("2x2", d.hitsFrom("fish", 0), "hits(\"fish\", line 1)");
            d.verify("after the deleted lines", new Random(3));
        });
        test("Enter inside a line, and joining two lines", () -> {
            Doc d = new Doc("top", "one two three two", "bottom two");
            d.split(1, 8);                               // "one two " | "three two"
            eq("2 3 4", d.hits("two"), "after Enter in the middle of line 2");
            eq("3", d.hits("three"), "hits(\"three\")");
            eq("4", d.hits("bottom"), "hits(\"bottom\")");
            d.split(2, 2);                               // "th" | "ree two": the word three is cut
            eq(0, d.index.count("three"), "count(\"three\") after Enter inside the word");
            eq("3", d.hits("th"), "hits(\"th\")");
            eq("4", d.hits("ree"), "hits(\"ree\")");
            eq("2 4 5", d.hits("two"), "hits(\"two\")");
            d.join(2);                                   // "three two" again
            eq("3", d.hits("three"), "after the two lines were joined again");
            eq(0, d.index.count("th"), "count(\"th\")");
            d.join(1);
            eq("2x2 3", d.hits("two"), "after joining back to the first text");
            d.verify("at the end", new Random(4));
        });
        test("4 000 random edits compared with the text", () -> {
            Random rnd = new Random(11);
            Doc d = new Doc("start");
            String[] pool = {"a", "an", "and", "ant", "the", "then", "cat", "act", "tac", "dog", "god", "x1", "1x", "zebra"};
            for (int step = 1; step <= 4000; step++) {
                StringBuilder t = new StringBuilder();
                for (int k = rnd.nextInt(6); k > 0; k--) t.append(pool[rnd.nextInt(pool.length)]).append(rnd.nextBoolean() ? " " : ", ");
                int n = d.lines.size(), kind = rnd.nextInt(10);
                if (kind < 4) d.set(rnd.nextInt(n), t.toString());
                else if (kind < 7 || n < 3) d.insert(rnd.nextInt(n + 1), t.toString());
                else if (kind < 9) d.delete(rnd.nextInt(n));
                else d.join(rnd.nextInt(n - 1));
                if (step % 200 == 0) d.verify("after " + step + " edits", rnd);
            }
        });
    }

    // ================================================================ Part D: speed

    private static final int N = 200_000;
    private static String bigFailure;                 // set when making the big text was too slow

    /** Different words: word(0) = "w0", word(35) = "wz", word(36) = "w10", ... */
    private static String word(int i) {
        return "w" + Integer.toString(i, 36);
    }

    /** Different words that all have the same ten letters: "abcdefghij" in another order. */
    private static String anagram(int k) {
        char[] pool = "abcdefghij".toCharArray();
        char[] out = new char[pool.length];
        for (int left = pool.length; left >= 1; left--) {
            int j = k % left;
            k /= left;
            out[pool.length - left] = pool[j];
            System.arraycopy(pool, j + 1, pool, j, left - 1 - j);
        }
        return new String(out);
    }

    /** The k-th number of 0 .. N-1 in a mixed order. */
    private static int mixed(int k) {
        return (int) (k * 7919L % N);
    }

    /**
     * Runs body for i = 0 .. times-1 and returns the seconds it took. The clock is read after
     * every 500 calls; when the limit is passed the test fails at once.
     */
    private static double timed(String what, int times, double limit, IntConsumer body) {
        long start = System.nanoTime();
        for (int i = 0; i < times; i++) {
            body.accept(i);
            if (i % 500 == 499) {
                double s = (System.nanoTime() - start) / 1e9;
                if (s > limit) {
                    throw new AssertionError(String.format("%s: stopped after %.1f s with only %d%% done (limit %.0f s)",
                        what, s, (int) (100L * (i + 1) / times), limit));
                }
            }
        }
        return (System.nanoTime() - start) / 1e9;
    }

    /** The text of line i of the big text: "the" is in every line, "u<i>" only in this line. */
    private static String bigLine(int i) {
        return "the u" + Integer.toString(i, 36) + " m" + (i % 1000);
    }

    /** A text of N lines, reported from the first line to the last. */
    private static Doc big() {
        if (bigFailure != null) throw new AssertionError(bigFailure + " (seen in an earlier test)");
        Doc d = new Doc();
        for (int i = 0; i < N; i++) {
            d.lines.add(new L());
            d.texts.add(bigLine(i));
        }
        d.renumber(0);
        try {
            timed("indexing a text of " + N + " lines", N, 15, i -> d.index.lineChanged(d.lines.get(i), "", d.texts.get(i)));
        } catch (AssertionError e) {
            bigFailure = e.getMessage();
            throw e;
        }
        return d;
    }

    private static void partSpeed() {
        header(3);
        test("the map with 200 000 words: put, get, words, remove", () -> {
            WordMap<Integer> m = new FastWordMap<>();
            timed("200 000 calls of put() with new words", N, 4, i -> m.put(word(mixed(i)), i));
            eq(N, m.size(), "size()");
            long[] sum = {0};
            timed("2 000 000 calls of get()", 2_000_000, 4, i -> {
                Integer v = m.get(word(i % (2 * N)));        // half of them are not in the map
                if (v != null) sum[0]++;
            });
            eq(1_000_000L, sum[0], "number of words found");
            int[] seen = {0};
            Iterator<String> it = m.words();
            timed("reading all the words", N, 4, i -> {
                it.next();
                seen[0]++;
            });
            check(!it.hasNext(), "words() gives more than size() words");
            timed("200 000 calls of remove()", N, 4, i -> m.remove(word(i)));
            eq(0, m.size(), "size() at the end");
        });
        test("the map with 200 000 words made of the same ten letters", () -> {
            WordMap<Integer> m = new FastWordMap<>();
            timed("200 000 calls of put()", N, 4, i -> m.put(anagram(i), i));
            eq(N, m.size(), "size()");
            timed("600 000 calls of get()", 600_000, 4, i -> {
                Integer v = m.get(anagram(i % N));
                if (v == null || v != i % N) throw new AssertionError("get(\"" + anagram(i % N) + "\") is " + v);
            });
        });
        test("words that come and go: 1 000 000 new words, never more than 20 000 at a time", () -> {
            WordMap<Integer> m = new FastWordMap<>();
            int window = 20_000;
            timed("1 000 000 times put(new word), remove(old word)", 1_000_000, 6, i -> {
                m.put(word(i), i);
                if (i >= window) m.remove(word(i - window));
            });
            eq(window, m.size(), "size()");
            timed("1 000 000 calls of get() for words that are not there", 1_000_000, 4, i -> {
                if (m.get(word(2_000_000 + i)) != null) throw new AssertionError("a word that was never put was found");
            });
            int[] seen = {0};
            for (Iterator<String> it = m.words(); it.hasNext(); it.next()) seen[0]++;
            eq(window, seen[0], "number of words given by words()");
        });
        test("count() and lineCount() in a text of 200 000 lines: 2 000 000 calls", () -> {
            Doc d = big();
            eq(N, d.index.count("the"), "count(\"the\")");
            eq(N + 1001, d.index.words(), "words()");
            long[] sum = {0};
            timed("2 000 000 calls of count() and lineCount()", 1_000_000, 4, i -> {
                sum[0] += d.index.count(i % 3 == 0 ? "the" : i % 3 == 1 ? "u" + Integer.toString(mixed(i % N), 36) : "m" + i % 2000);
                sum[0] += d.index.lineCount("m" + i % 1000);
            });
            check(sum[0] > 0, "the counts are wrong");
        });
        test("a word that is in 600 000 lines; the lines are reported from the bottom, then mixed", () -> {
            final int m = 600_000;
            for (int order = 0; order < 2; order++) {
                Doc d = new Doc();
                for (int i = 0; i < m; i++) {
                    d.lines.add(new L());
                    d.texts.add(i % 3 == 0 ? "the the" : "the");
                }
                d.renumber(0);
                int o = order;
                timed(o == 0 ? "600 000 lines reported from the last line to the first" : "600 000 lines reported in a mixed order", m, 6, i -> {
                    int line = o == 0 ? m - 1 - i : (int) (i * 7919L % m);
                    d.index.lineChanged(d.lines.get(line), "", d.texts.get(line));
                });
                eq(m, d.index.lineCount("the"), "lineCount(\"the\")");
                eq(m + m / 3, d.index.count("the"), "count(\"the\")");
                Iterator<Hit> it = d.index.hits("the");
                for (int i = 0; i < 1000; i++) eq(i, it.next().line().number(), "row " + (i + 1) + " of hits(\"the\")");
                timed("100 000 of these lines deleted, from the top", 100_000, 4, i -> {
                    d.index.lineChanged(d.lines.get(i), d.texts.get(i), "");
                });
                eq(m - 100_000, d.index.lineCount("the"), "lineCount(\"the\") after the deletions");
            }
        });
        test("hits() in a text of 200 000 lines: the first rows, and rows from a line", () -> {
            Doc d = big();
            timed("300 000 times the first 20 rows of hits(\"the\")", 300_000, 4, i -> {
                Iterator<Hit> it = d.index.hits("the");
                for (int k = 0; k < 20; k++) {
                    if (it.next().line().number() != k) throw new AssertionError("row " + (k + 1) + " of hits(\"the\") is wrong");
                }
            });
            timed("300 000 times 5 rows of hits(\"the\", line)", 300_000, 5, i -> {
                int from = mixed(i % N);
                Iterator<Hit> it = d.index.hits("the", d.lines.get(from));
                for (int k = 0; k < 5 && from + k < N; k++) {
                    if (it.next().line().number() != from + k) throw new AssertionError("hits(\"the\", line " + (from + 1) + "): row " + (k + 1) + " is wrong");
                }
            });
            timed("300 000 times hits(\"m7\", line): a word that is in 200 lines", 300_000, 4, i -> {
                int from = mixed(i % N);
                Iterator<Hit> it = d.index.hits("m7", d.lines.get(from));
                int expected = from % 1000 <= 7 ? from - from % 1000 + 7 : from - from % 1000 + 1007;
                if (expected < N ? it.next().line().number() != expected : it.hasNext()) {
                    throw new AssertionError("hits(\"m7\", line " + (from + 1) + ") starts at the wrong line");
                }
            });
        });
        test("editing a text of 200 000 lines: 300 000 changed lines, 2 000 new lines at the top", () -> {
            Doc d = big();
            timed("300 000 lines changed", 300_000, 6, i -> {
                int line = mixed(i % N);
                String t = d.texts.get(line);
                d.set(line, i % 2 == 0 ? t.replace("the ", "") + " x" + i % 50 : "the " + t);
            });
            timed("2 000 new lines at the top of the text", 2_000, 6, i -> d.insert(0, "the top" + i));
            eq(d.expected("top5", 0), d.hits("top5"), "hits(\"top5\")");
            int[] rows = {0};
            Iterator<Hit> it = d.index.hits("the");
            int last = -1;
            while (it.hasNext()) {
                int n = it.next().line().number();
                check(n > last, "hits(\"the\") is not in the order of the text after the edits");
                check(Words.of(d.texts.get(n)).contains("the"), "hits(\"the\") gives line " + (n + 1) + ", which does not have the word");
                last = n;
                rows[0]++;
            }
            eq(d.index.lineCount("the"), rows[0], "number of rows of hits(\"the\")");
            eq(d.expected("m7", 150_000), d.hitsFrom("m7", 150_000), "hits(\"m7\", line 150 001)");
        });
    }

    // ================================================================ helpers

    private static void header(int p) {
        part = p;
        System.out.println();
        System.out.println("---- " + TITLES[p] + " ----");
    }

    private static void test(String name, Test t) {
        total[part]++;
        try {
            t.run();
            passed[part]++;
            System.out.println("[PASS] " + name);
        } catch (UnsupportedOperationException e) {
            System.out.println("[TODO] " + name + "  -> not implemented: " + where(e));
        } catch (AssertionError e) {
            System.out.println("[FAIL] " + name + "  -> " + e.getMessage());
        } catch (Throwable e) {
            System.out.println("[FAIL] " + name + "  -> " + e.getClass().getSimpleName() + ": " + e.getMessage() + "  at " + where(e));
        }
    }

    private static String where(Throwable e) {
        for (StackTraceElement s : e.getStackTrace()) {
            String c = s.getClassName();
            if (c.startsWith("search.FastWordMap") || c.startsWith("search.LiveWordIndex")) {
                String simple = c.substring(c.lastIndexOf('.') + 1).replace('$', '.');
                return simple + "." + s.getMethodName() + "() line " + s.getLineNumber();
            }
        }
        return "?";
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void eq(Object expected, Object actual, String what) {
        boolean same = (expected == null) ? actual == null : expected.equals(actual);
        if (!same) throw new AssertionError(what + ": expected <" + expected + "> but got <" + actual + ">");
    }

    private static void throwsEx(Class<? extends Throwable> type, Runnable r, String what) {
        try {
            r.run();
        } catch (UnsupportedOperationException e) {
            throw e;
        } catch (Throwable e) {
            if (type.isInstance(e)) return;
            throw new AssertionError(what + ": expected " + type.getSimpleName() + " but got " + e.getClass().getSimpleName());
        }
        throw new AssertionError(what + ": expected " + type.getSimpleName() + " but nothing was thrown");
    }
}
