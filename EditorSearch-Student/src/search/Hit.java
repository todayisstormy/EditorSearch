package search;

/** Given code (do not change): one row of a search result: a line, and how often the word is in it. */
public final class Hit {

    private final Line line;
    private final int times;

    public Hit(Line line, int times) {
        this.line = line;
        this.times = times;
    }

    /** A line that has the word. */
    public Line line() {
        return line;
    }

    /** How many times the word is in that line (at least 1). */
    public int times() {
        return times;
    }

    @Override
    public String toString() {
        return (line.number() + 1) + (times == 1 ? "" : "x" + times);
    }
}
