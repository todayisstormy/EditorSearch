package search;

import editor.Editor;
import stats.Words;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Given code (do not change): watches the editor and tells your WordIndex which line changed,
 * with lineChanged(line, before, after) only.
 *
 *  - It keeps one Line object for every line of the text and keeps the numbers of these
 *    objects right when lines are added or deleted.
 *  - A word that is being typed or changed is reported when the editing of that word is
 *    finished: a space or a punctuation mark is typed, Enter is pressed, or the cursor moves
 *    away. Until then the index still has the old words of that line.
 *  - A change that leaves the words of a line as they were (a space, a comma) is not reported.
 *  - Enter is reported as two calls (the shortened line, the new line); joining two lines as
 *    two calls (the line that disappears, the line that stays).
 *  - After Undo, Redo, or a click on another version, only the lines that are different are
 *    reported.
 *
 * If your class throws (for example "not implemented yet"), the editor keeps working and the
 * error is shown in the Search tab.
 */
public class SearchTracker {

    /** The Line object of one line; `reported` is the text your index was told last. */
    private static final class Handle implements Line {
        int number;
        String reported = "";

        @Override
        public int number() {
            return number;
        }

        @Override
        public String toString() {
            return "line " + (number + 1);
        }
    }

    private final Editor editor;
    private WordIndex index;
    private final List<Handle> lines = new ArrayList<>();
    private int pendingLine = -1;                 // line with a change not reported yet
    private String lastError = "";
    private String lastCall = "";
    private long calls;

    /** editor may be null (when the editor of the earlier assignment is not ready). */
    public SearchTracker(Editor editor) {
        this.editor = editor;
        reset();
    }

    /** Your index, or null if new LiveWordIndex() failed. */
    public WordIndex index() {
        return index;
    }

    /** Message of the last exception thrown by your classes ("" if none). */
    public String lastError() {
        return lastError;
    }

    /** The last lineChanged() call, as text. */
    public String lastCall() {
        return lastCall;
    }

    /** Number of lineChanged() calls made so far. */
    public long callCount() {
        return calls;
    }

    /** True while the line under the cursor has a change that is not reported yet. */
    public boolean pending() {
        return pendingLine >= 0;
    }

    /** The Line object of line i of the text, or null if there is no such line. */
    public Line line(int i) {
        return i >= 0 && i < lines.size() ? lines.get(i) : null;
    }

    // ------------------------------------------------------------ called by EditSession

    /** A new document: a new LiveWordIndex, told about every line of the text. */
    public void reset() {
        lastError = "";
        lastCall = "";
        lines.clear();
        pendingLine = -1;
        try {
            index = new LiveWordIndex();
        } catch (RuntimeException e) {
            index = null;
            lastError = "new LiveWordIndex() failed: " + describe(e);
        }
        if (editor == null) return;
        try {
            int n = editor.lineCount();
            for (int i = 0; i < n; i++) lines.add(new Handle());
            renumber(0);
            for (int i = 0; i < n; i++) sync(i);
        } catch (RuntimeException e) {
            // the editor is not ready: nothing to index
        }
    }

    /** A character was typed, or deleted, in the line of the cursor. */
    public void lineEdited(char typed) {
        if (editor == null) return;
        int line = editor.cursorLine();
        pendingLine = line;
        boolean separator = typed != 0 && !Words.isWordChar(typed) && !Words.isJoiner(typed);
        boolean wordGone = typed == 0 && !Words.touches(editor.lineText(line), editor.cursorColumn());
        if (separator || wordGone) {
            finishWord();
        }
    }

    /** Line `line` was just split in two by Enter. */
    public void lineSplit(int line) {
        if (editor == null || line >= lines.size()) return;
        pendingLine = -1;
        lines.add(line + 1, new Handle());
        renumber(line + 1);
        sync(line);
        sync(line + 1);
    }

    /** Lines `line` and `line + 1` were just joined into one. */
    public void linesJoined(int line) {
        if (editor == null || line + 1 >= lines.size()) return;
        pendingLine = -1;
        report(lines.get(line + 1), "");          // while every line still has its number
        lines.remove(line + 1);
        renumber(line + 1);
        sync(line);
    }

    /** The editing of the current word is finished: report the change of that line, if any. */
    public void finishWord() {
        if (pendingLine < 0) return;
        int line = pendingLine;
        pendingLine = -1;
        if (editor != null && line < lines.size()) sync(line);
    }

    /**
     * The text may have changed anywhere (Undo, Redo, another version): the equal lines at the
     * top and at the bottom are skipped and only the lines between them are reported.
     */
    public void resync() {
        if (editor == null) return;
        pendingLine = -1;
        int n = editor.lineCount(), old = lines.size();
        String[] now = new String[n];
        for (int i = 0; i < n; i++) now[i] = editor.lineText(i);
        int top = 0;
        while (top < n && top < old && sameWords(now[top], lines.get(top).reported)) top++;
        int bottom = 0;
        while (bottom < n - top && bottom < old - top
            && sameWords(now[n - 1 - bottom], lines.get(old - 1 - bottom).reported)) bottom++;
        int oldMiddle = old - top - bottom, newMiddle = n - top - bottom;
        for (int k = newMiddle; k < oldMiddle; k++) report(lines.get(top + k), "");   // lines that disappear
        for (int k = oldMiddle - 1; k >= newMiddle; k--) lines.remove(top + k);
        for (int k = oldMiddle; k < newMiddle; k++) lines.add(top + k, new Handle()); // lines that are new
        renumber(top);
        for (int k = 0; k < newMiddle; k++) report(lines.get(top + k), now[top + k]);
    }

    // ------------------------------------------------------------ reporting

    private void renumber(int from) {
        for (int i = from; i < lines.size(); i++) lines.get(i).number = i;
    }

    private static boolean sameWords(String a, String b) {
        return a.equals(b) || Words.of(a).equals(Words.of(b));
    }

    private void sync(int line) {
        report(lines.get(line), editor.lineText(line));
    }

    /** Calls lineChanged() if the words of the line are not the words that were reported last. */
    private void report(Handle h, String now) {
        if (sameWords(now, h.reported)) return;
        String before = h.reported;
        h.reported = now;
        calls++;
        lastCall = "lineChanged(" + h + ", " + quote(before) + ", " + quote(now) + ")";
        if (index == null) return;
        try {
            index.lineChanged(h, before, now);
            if (lastError.startsWith("not implemented")) lastError = "";
        } catch (RuntimeException e) {
            lastError = describe(e);
        }
    }

    private static String quote(String s) {
        return "\"" + (s.length() <= 18 ? s : s.substring(0, 16) + "...") + "\"";
    }

    // ------------------------------------------------------------ checking

    /**
     * Reads the whole text again in a simple way and compares the result with your index:
     * words(), and for every word count(), lineCount() and every row of hits().
     * The first line of the report says OK or how many problems were found.
     */
    public String check() {
        finishWord();
        if (index == null) return "No index: " + lastError;
        if (editor == null) return "No editor";
        StringBuilder problems = new StringBuilder();
        int found = 0;
        try {
            Map<String, TreeMap<Integer, Integer>> expected = new HashMap<>();
            for (int i = 0; i < editor.lineCount(); i++) {
                for (String w : Words.of(editor.lineText(i))) {
                    expected.computeIfAbsent(w, k -> new TreeMap<>()).merge(i, 1, Integer::sum);
                }
            }
            if (index.words() != expected.size()) {
                found += note(problems, "words() is " + index.words() + " but the text has " + expected.size() + " different words");
            }
            int middle = lines.size() / 2;
            for (Map.Entry<String, TreeMap<Integer, Integer>> e : expected.entrySet()) {
                if (found >= 12) break;
                String w = e.getKey();
                int all = 0;
                for (int t : e.getValue().values()) all += t;
                if (index.count(w) != all) found += note(problems, "count(\"" + w + "\") is " + index.count(w) + " but the text has it " + all + " time(s)");
                if (index.lineCount(w) != e.getValue().size()) {
                    found += note(problems, "lineCount(\"" + w + "\") is " + index.lineCount(w) + " but " + e.getValue().size() + " line(s) have it");
                }
                found += compare(problems, "hits(\"" + w + "\")", index.hits(w), e.getValue());
                found += compare(problems, "hits(\"" + w + "\", line " + (middle + 1) + ")", index.hits(w, lines.get(middle)), e.getValue().tailMap(middle));
            }
            String absent = "zzznotinthetext";
            if (!expected.containsKey(absent) && (index.count(absent) != 0 || index.lineCount(absent) != 0 || index.hits(absent).hasNext())) {
                found += note(problems, "a word that is not in the text must have count 0 and no hits");
            }
        } catch (RuntimeException e) {
            found += note(problems, "exception: " + describe(e));
        }
        return (found == 0 ? "OK: every word, count and place is right" : found + " problem(s) found") + "\n" + problems;
    }

    private int compare(StringBuilder problems, String what, Iterator<Hit> it, Map<Integer, Integer> expected) {
        int row = 0;
        for (Map.Entry<Integer, Integer> e : expected.entrySet()) {
            row++;
            if (!it.hasNext()) return note(problems, what + " stops after " + (row - 1) + " row(s); it must have " + expected.size());
            Hit hit = it.next();
            if (hit == null || hit.line() != lines.get(e.getKey()) || hit.times() != e.getValue()) {
                return note(problems, what + ": row " + row + " is " + (hit == null ? "null" : "line " + hit) + " but it must be line "
                    + (e.getKey() + 1) + (e.getValue() == 1 ? "" : "x" + e.getValue()));
            }
        }
        return it.hasNext() ? note(problems, what + " has more than " + expected.size() + " row(s)") : 0;
    }

    private static int note(StringBuilder sb, String text) {
        sb.append("- ").append(text).append('\n');
        return 1;
    }

    /** Short description of an exception, pointing at the student's code. */
    public static String describe(RuntimeException e) {
        String where = "";
        for (StackTraceElement s : e.getStackTrace()) {
            String c = s.getClassName();
            if (c.startsWith("search.FastWordMap") || c.startsWith("search.LiveWordIndex")) {
                where = c.substring(c.lastIndexOf('.') + 1).replace('$', '.') + "." + s.getMethodName() + "()";
                break;
            }
        }
        if (e instanceof UnsupportedOperationException) {
            return "not implemented yet: " + where;
        }
        return e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " (" + e.getMessage() + ")")
            + (where.isEmpty() ? "" : " in " + where);
    }
}
