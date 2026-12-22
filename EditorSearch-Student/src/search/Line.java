package search;

/**
 * Given code (do not change): one line of the text, as the index sees it.
 *
 * A Line object stands for the same line as long as that line exists, even when lines are
 * added or deleted above it. Its number is NOT fixed: number() always gives the place of the
 * line in the text NOW (0 = first line), so the number of a line changes when a line is added
 * or deleted above it. The order of two lines that both exist never changes.
 *
 * You never create Line objects and you cannot read the text of a line: the given code tells
 * your index what changed (WordIndex.lineChanged).
 */
public interface Line {

    /** The number of this line now; 0 is the first line. Costs O(1). */
    int number();
}
