package search;

import stats.Words;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * YOUR CLASS (parts B and C): where every word of the text is. The exact behaviour and the
 * time target of every method are written in WordIndex. Keep the words in a WordMap (your
 * FastWordMap); design everything else yourself.
 */
public class LiveWordIndex implements WordIndex {

    // TODO: your own fields, nested classes and private helper methods (no java.util collections).
    public LiveWordIndex() {
        // TODO: initialise your fields
    }

    @Override
    public void lineChanged(Line line, String before, String after) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public int count(String word) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public int lineCount(String word) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public int words() {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Iterator<Hit> hits(String word) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Iterator<Hit> hits(String word, Line from) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    /** Gives the lines of one word from a starting point to the bottom of the text. */
    private static class HitIterator implements Iterator<Hit> {

        @Override
        public boolean hasNext() {
            // TODO
            throw new UnsupportedOperationException("not implemented yet");
        }

        @Override
        public Hit next() {
            // TODO
            throw new UnsupportedOperationException("not implemented yet");
        }
    }
}
