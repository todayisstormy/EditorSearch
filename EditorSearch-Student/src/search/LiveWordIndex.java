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

    //-----------------------------[skip list]---------------------------------------------------------------------------
    private class skiplist{
        //-----------------------------inner class--------------------------------------------------------
        private class Node{
            Node next;
            Node prev;
            Node up;
            Node down;
            Hit hit;

            public Node(Hit hit){
                next = null;
                prev = null;
                up = null;
                down = null;
                this.hit = hit;
            }   
        }
        private class Level{
            private int height;
            private Node head;
            private Node tail;

            public Level(int height){
                head = new Node(null);
                tail = new Node(null);
                this.height = height;
            }
        }
        //-------------------------------------------------------------------------------------------------------
        private int maxHeight = -1;
        private Level maxLevel = null;

        public skiplist(){
            addLevel();
        }

        public void add(Hit hit, int delta){

        }

        public Hit firstFrom(Hit hit){}

        public Hit first(){}

        public int size(){}


      //--------------------------------------helper methods------------------------------------------------------------------
      private Node find(Hit hit){
        ma

      }

      private void addLevel(){
        Level level = new Level(maxHeight + 1);
        if(maxHeight > 0){
            maxLevel.head.up = level.head;
            maxLevel.tail.up = level.tail;
        }
        maxLevel = level;
        maxHeight++;
      }
      //-----------------------------------------------------------------------------------------------------------
    }
}

