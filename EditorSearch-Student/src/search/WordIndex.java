package search;

import java.util.Iterator;

/**
 * Parts B and C. Answers "where is this word?" without looking at the text.
 * Do not change this file; write the class LiveWordIndex.
 *
 * The given code (SearchTracker) calls lineChanged() whenever the words of a line changed.
 * Your class learns the text ONLY from these calls; a search must never read the text again.
 *
 * A word is a non-empty string of the characters a-z and 0-9 (stats.Words.of(text) gives the
 * clean words of a text). count, lineCount and hits throw IllegalArgumentException for null,
 * "" and any other string.
 *
 * n is the number of different words of the text, L the length of the given word and
 * m the number of lines that have the given word.
 */
public interface WordIndex {

    /**
     * The text of this line was `before` and is now `after`.
     *   - A new line:      before is "".
     *   - A deleted line:  after is ""; after this call the Line object is never used again.
     *   - `before` is always exactly the `after` of the last call for this line.
     * Line numbers may have changed between two calls (lines added or deleted), but when this
     * method is called every line that your index knows has its right number().
     * Throws IllegalArgumentException if an argument is null; then nothing changes.
     * Target: O(L + log m) expected for every word that the line gained or lost.
     */
    void lineChanged(Line line, String before, String after);

    /** How many times this word is in the whole text; 0 if it is not there. Target: O(L) expected. */
    int count(String word);

    /** How many lines have this word; 0 if it is not there. Target: O(L) expected. */
    int lineCount(String word);

    /** Number of different words in the text. Target: O(1). */
    int words();

    /**
     * The lines that have this word, from the top of the text to the bottom, each line once.
     * An empty iterator if the word is not in the text. hasNext() changes nothing; next()
     * after the last line throws NoSuchElementException. The iterator is not used after the
     * next lineChanged().
     * Target: making the iterator O(L) expected; every row O(1).
     */
    Iterator<Hit> hits(String word);

    /**
     * The same, but starting at line `from`: the first row is the first line that has the word
     * and is not above `from` (`from` itself if it has the word). `from` is any line of the text.
     * Throws IllegalArgumentException if from is null.
     * Target: making the iterator O(L + log m) expected; every row O(1).
     */
    Iterator<Hit> hits(String word, Line from);
}
