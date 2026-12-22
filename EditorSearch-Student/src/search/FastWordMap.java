package search;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * YOUR CLASS (part A): a value for every word. The exact behaviour and the time target of
 * every method are written in WordMap. Design the fields and the helper classes yourself.
 */
public class FastWordMap<V> implements WordMap<V> {

    // TODO: your own fields, nested classes and private helper methods (no java.util collections).
    public FastWordMap() {
        // TODO: initialise your fields
    }

    @Override
    public V get(String word) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public V put(String word, V value) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public V remove(String word) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public int size() {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Iterator<String> words() {
        return new WordIterator();
    }

    /** Gives every word of the map once. */
    private class WordIterator implements Iterator<String> {

        WordIterator() {
            // TODO: initialise your fields
        }

        @Override
        public boolean hasNext() {
            // TODO
            throw new UnsupportedOperationException("not implemented yet");
        }

        @Override
        public String next() {
            // TODO
            throw new UnsupportedOperationException("not implemented yet");
        }
    }
}
