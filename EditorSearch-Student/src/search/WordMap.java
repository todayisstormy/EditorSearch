package search;

import java.util.Iterator;

/**
 * Part A. Something is remembered for every word: put(word, value) stores it, get(word) gives
 * it back. Do not change this file; write the class FastWordMap.
 *
 * A word is a non-empty string of the characters a-z and 0-9. Every method that takes a word
 * throws IllegalArgumentException for null, "" and any other string, and changes nothing.
 *
 * n is the number of words in the map and L the length of the given word.
 * "Expected" means: on average, when the words are ordinary words; the worst case may be slower.
 */
public interface WordMap<V> {

    /**
     * The value stored for this word, or null if the word is not in the map.
     * Target: O(L) expected; it must not depend on n.
     */
    V get(String word);

    /**
     * Stores the value for this word. If the word already has a value, the new value replaces
     * it. Returns the old value, or null if the word was not in the map.
     * Throws IllegalArgumentException if value is null.
     * Target: O(L) expected (now and then a call may reorganise the whole map, as a dynamic
     * array does when it is full).
     */
    V put(String word, V value);

    /**
     * Forgets this word and its value. Returns the value it had, or null if the word was not
     * in the map (then nothing changes). A forgotten word must not slow down later calls.
     * Target: O(L) expected.
     */
    V remove(String word);

    /** Number of words in the map. Target: O(1). */
    int size();

    /**
     * Every word of the map exactly once, in any order. The map must not change while the
     * iterator is used. hasNext() changes nothing; next() after the last word throws
     * NoSuchElementException.
     * Target: making the iterator O(1); reading all the words O(n) when the map never had
     * many more words than it has now.
     */
    Iterator<String> words();
}
