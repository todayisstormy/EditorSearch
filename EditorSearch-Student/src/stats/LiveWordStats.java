package stats;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * YOUR CLASS: the words of the document and how many times each one is used.
 * The exact behaviour and the time target of every method are written in WordStats.
 */
public class LiveWordStats implements WordStats {

    // TODO: your own fields, nested classes and private helper methods (no java.util collections).

    public LiveWordStats() {
        // TODO: initialise your fields
    }

    @Override
    public void add(String word) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public void remove(String word) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public int count(String word) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public int size() {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public int total() {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Iterator<WordCount> iterator() {
        return new OrderIterator();
    }

    // ------------------------------------------------------------ the list in order

    /**
     * Gives the words in the order of the list, one row for each call of next().
     * It only reads the structure; it never changes it.
     */
    private class OrderIterator implements Iterator<WordCount> {

        OrderIterator() {
            // TODO: initialise your fields
        }

        @Override
        public boolean hasNext() {
            // TODO
            throw new UnsupportedOperationException("not implemented yet");
        }

        @Override
        public WordCount next() {
            // TODO
            throw new UnsupportedOperationException("not implemented yet");
        }
    }
}
