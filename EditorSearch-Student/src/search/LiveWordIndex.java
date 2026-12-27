package search;

import stats.Words;

import java.util.Iterator;
import java.util.NoSuchElementException;

import ds.DynamicArray;

/**
 * YOUR CLASS (parts B and C): where every word of the text is. The exact behaviour and the
 * time target of every method are written in WordIndex. Keep the words in a WordMap (your
 * FastWordMap); design everything else yourself.
 */
public class LiveWordIndex implements WordIndex {

     private class WordInfo{
        private int count;      //all repeation times in the whole text
        private SkipList hits;     //all lines and times in every line
    }
    WordMap<WordInfo> infoMap;
    public LiveWordIndex() {
         infoMap = new FastWordMap<>(100);
    }

    @Override
    public void lineChanged(Line line, String before, String after) {
        if(line == null || before == null || after == null)
            throw new IllegalArgumentException();

        FastWordMap<Integer> delta = new FastWordMap<>(10);
        String word = "";
        int count = 0;

        for(int i = 0; i < before.length(); i++){
            char charecter = before.charAt(i);
            if(charecter != ' '){
                word += charecter;
            }
            else{
                if(delta.get(word) != null){
                    count = delta.get(word);
                }
                delta.put(word, count - 1);
                count = 0;
                word = "";
            }
        }

        for(int i = 0; i < after.length(); i++){
            char charecter = after.charAt(i);
            if(charecter != ' '){
                word += charecter;
            }
            else{
                if(delta.get(word) != null){
                    count = delta.get(word);
                }
                delta.put(word, count + 1);
                count = 0;
                word = "";
            }
        }

        SkipList hits;
        WordInfo info;
        boolean found;
        for(String key : delta.keySet()){
            count = delta.get(key);
            if(count == 0)
                continue;
            try{
                info = infoMap.get(key);
                hits = info.hits;
                found = false;
                for(int i = 0; i < hits.size(); i++){
                if(hits.get(i).line() == line){// todo get good
                    hits.add(hits.get(i), count);
                   // hits.get(i).add(count);
                    found = true;
                }
            }
            } catch (NullPointerException e) {
                info = new WordInfo();
                info.hits = new SkipList();
                infoMap.put(key, info);
                hits = info.hits;
                found = false;
            }
            
            if(!found){
                //check add the new hit to the hits list
                hits.add(new Hit(line, 0), count);
                info.count += count;
            }

    
        }


        
    }

    @Override
    public int count(String word) {
         WordInfo info = infoMap.get(word);
         return info.count;
    }

    @Override
    public int lineCount(String word) {
        WordInfo info = infoMap.get(word);
        return info.hits.size();
    }

    @Override
    public int words() {
        return infoMap.size();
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

    private class SkipList {
        private class Node {
            Node next;
            Node prev;
            Node up;
            Node down;
            Hit hit;

            public Node(Hit hit) {
                this.hit = hit;
            }
        }
        private class Level {
            private int height;
            private Node head;
            private Node tail;
            Level prev;
            Level next;

            public Level(int height) {
                this.height = height;
                head = new Node(null);
                tail = new Node(null);
                head.next = tail;
                tail.prev = head;
            }
        }

        private int maxHeight = -1;
        private Level maxLevel = null;
        private Level baseLevel = null;
        private int size = 0;

        public SkipList() {
            addLevel();
        }

        public void add(Hit hit, int delta) {
            int newTimes = hit.times() + delta;
            Hit updatedHit = new Hit(hit.line(), newTimes);

            DynamicArray<Node> path = find(hit.line());
            Node predecessor = path.getLast();
            Node candidate = predecessor.next;

            if (candidate != baseLevel.tail && candidate.hit.line().number() == hit.line().number()) {
                Node current = candidate;
                while (current != null) {
                    current.hit = updatedHit;
                    current = current.up;
                }

                if (newTimes == 0) {
                    remove(candidate);
                }
                return;
            }

            if (newTimes == 0) {
                return;
            }

            int towerHeight = randomHeight();
            while (maxHeight < towerHeight) {
                addLevel();
            }

            path = find(hit.line());
            predecessor = path.getLast();

            Node lowerNode = new Node(updatedHit);
            insertAfter(predecessor, lowerNode);
            path.removeLast();

             for (int i = 1; i <= towerHeight; i++) {
                Node upperPredecessor = path.getLast();
                path.removeLast();

                Node upperNode = new Node(updatedHit);
                insertAfter(upperPredecessor, upperNode);

                upperNode.down = lowerNode;
                lowerNode.up = upperNode;
                lowerNode = upperNode;
            }  

        size++;
    }

    private void insertAfter(Node predecessor, Node newNode) {
         newNode.prev = predecessor;
         newNode.next = predecessor.next;
         predecessor.next.prev = newNode;
         predecessor.next = newNode;
    }

    public Hit get(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("index " + index + " outside [0, " + size + ")");
        }

        Node node = baseLevel.head.next;
        for (int i = 0; i < index; i++) {
            node = node.next;
        }
        return node.hit;
    }

    public Hit get(Line line) {
        if (line == null) {
            throw new IllegalArgumentException();
        }

        Node predecessor = find(line).getLast();
        Node candidate = predecessor.next;

        if (candidate == baseLevel.tail
                || candidate.hit.line().number() != line.number()) {
            return null;
        }
        return candidate.hit;
    }

    public Line firstFrom(Line line) {
         Node node = baseLevel.head;
         while (node.next != baseLevel.tail) {
            node = node.next;
            if (node.hit.line().number() > line.number()) {
                return node.hit.line();
            }
        }
        return null;
    }

    public int size() {
        return size;
    }

    private void remove(Node node) {
        while (node.up != null) {
            node = node.up;
        }

        while (node != null) {
            Node lowerNode = node.down;

            node.prev.next = node.next;
            node.next.prev = node.prev;

            if (lowerNode != null) {
                lowerNode.up = null;
            }
            node.prev = null;
            node.next = null;
            node.up = null;
            node.down = null;
            node = lowerNode;
        }
        size--;
    }

    private DynamicArray<Node> find(Line line) {
        DynamicArray<Node> path = new DynamicArray<>();
        Level level = maxLevel;
        Node node = level.head;
        int target = line.number();

        while (level != null) {
            while (node.next != level.tail && node.next.hit.line().number() < target) {
                node = node.next;
            }

            path.addLast(node);

            if (level == baseLevel) {
                break;
            }

            node = node.down;
            level = level.prev;
        }

        return path;
    }

    private void addLevel() {
        Level newLevel = new Level(maxHeight + 1);
        if (maxLevel == null) {
            baseLevel = newLevel;
        } else {
            newLevel.prev = maxLevel;
            newLevel.head.down = maxLevel.head;
            newLevel.tail.down = maxLevel.tail;

            maxLevel.next = newLevel;
            maxLevel.head.up = newLevel.head;
            maxLevel.tail.up = newLevel.tail;
        }

        maxLevel = newLevel;
        maxHeight++;
    }

    private int randomHeight() {
        int height = 0;
        while (Math.random() < 0.5) {
            height++;
        }
        return height;
    }
}
}

