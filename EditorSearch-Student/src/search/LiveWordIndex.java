package search;

import stats.Words;

import java.util.List;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Random;

import ds.DynamicArray;

/**
 * YOUR CLASS (parts B and C): where every word of the text is. The exact
 * behaviour and the
 * time target of every method are written in WordIndex. Keep the words in a
 * WordMap (your
 * FastWordMap); design everything else yourself.
 */
public class LiveWordIndex implements WordIndex {

    private class WordInfo {
        private int infoCount; // all repeation times in the whole text
        private SkipList lines; // all lines and times in every line
    }

    WordMap<WordInfo> infoMap;

    public LiveWordIndex() {
        infoMap = new FastWordMap<>();
    }

    private void calculateDelta(WordMap<Integer> delta, String s, int del) {

        Integer count = 0;
        List<String> stringWords = Words.of(s);

        for (String word : stringWords) {
            count = delta.get(word);
            if (count == null)
                count = 0;

            delta.put(word, count + del);
            count = 0;
        }
    }

    // -----------------------------[methods]-------------------------------
    @Override
    public void lineChanged(Line line, String before, String after) {
        if (line == null || before == null || after == null)
            throw new IllegalArgumentException();

        WordMap<Integer> delta = new FastWordMap<>(20);

        calculateDelta(delta, before, -1);
        calculateDelta(delta, after, 1);

        WordInfo info;

        Iterator<String> wordsIterator = delta.words();

        while (wordsIterator.hasNext()) {
            String word = wordsIterator.next();

            int wordCount = delta.get(word);
            if (wordCount == 0)
                continue;

            info = infoMap.get(word);
            if (info == null) {
                info = new WordInfo();

                info.lines = new SkipList();
                info.lines.put(line, wordCount);

                info.infoCount = wordCount;

                infoMap.put(word, info);
            } else {
                info.infoCount += wordCount;
                if (info.infoCount == 0)
                    infoMap.remove(word);
                else
                    info.lines.put(line, wordCount);
            }
        }
    }

    @Override
    public int count(String word) {
        WordInfo info = infoMap.get(word);
        return info == null ? 0 : info.infoCount;
    }

    @Override
    public int lineCount(String word) {
        WordInfo info = infoMap.get(word);
        return info == null ? 0 : info.lines.size();
    }

    @Override
    public int words() {
        return infoMap.size();
    }

    // ---------------------------------[Iterators]--------------------------------------
    @Override
    public Iterator<Hit> hits(String word) {
        WordInfo info = infoMap.get(word);
        SkipList list = info == null ? new SkipList() : info.lines;
        return new HitIterator(list.nodes());
    }

    @Override
    public Iterator<Hit> hits(String word, Line from) {
        if (from == null)
            throw new IllegalArgumentException();

        WordInfo info = infoMap.get(word);
        SkipList list = info == null ? new SkipList() : info.lines;
        return new HitIterator(list.nodes(from));
    }

    /**
     * Gives the lines of one word from a starting point to the bottom of the text.
     */
    private static class HitIterator implements Iterator<Hit> {
        Iterator<SkipList.Node> nodes;

        public HitIterator(Iterator<SkipList.Node> itrator) {
            nodes = itrator;
        }

        @Override
        public boolean hasNext() {
            return nodes.hasNext();
        }

        @Override
        public Hit next() {
            if (!hasNext())
                throw new NoSuchElementException();

            SkipList.Node node = nodes.next();
            Hit hit = new Hit(node.line, node.times);
            return hit;
        }
    }

    // --------------------------------[special-SkipList]---------------------------------
    private class SkipList {

        public class Node {
            Node next;
            Node prev;
            Node down;
            Node up;
            Integer times;
            Line line;

            private Node(Line line, Integer times) {
                this.line = line;
                this.times = times;
                this.next = null;
                this.prev = null;
                this.down = null;
                this.up = null;
            }
        }

        private int hight;
        private Node start;
        private int size;
        private DynamicArray<Node> searchPath;
        Random random = new Random();

        public SkipList() {
            start = new Node(null, null);
            start.next = new Node(null, null);
            start.next.prev = start;
            searchPath = new DynamicArray<>();
            hight = 0;
            size = 0;
        }

        // ------------------------------[helper
        // classes]-------------------------------------
        private Node search(Line keyLine) {
            for (int i = searchPath.size() - 1; i >= 0; i--)
                searchPath.remove(i);

            Node current = start;

            while (current.down != null) {
                searchPath.addLast(current);
                current = current.down;

                while (nextKeyNotBig(keyLine, current.next.line))
                    current = current.next;
            }

            return current;
        }

        private boolean nextKeyNotBig(Line keyLine, Line nextKey) {
            if (nextKey == null)
                return false;

            if (keyLine.number() >= nextKey.number())
                return true;
            else
                return false;
        }

        private Node insertAfterAbove(Node previous, Node down, Node node) {

            node.prev = previous;
            node.next = previous.next;
            previous.next = node;
            node.next.prev = node;

            node.down = down;
            if (down != null)
                down.up = node;

            return node;
        }

        private void addLevel() {
            Node tail = start.next;
            Node newHead = new Node(null, null);
            Node newTail = new Node(null, null);

            newHead.next = newTail;
            newTail.prev = newHead;

            newHead.down = start;
            start.up = newHead;
            newTail.down = tail;
            tail.up = newTail;

            start = newHead;
            hight++;
        }

        // -----------------------------------[methods]-------------------------------------
        public void put(Line line, Integer delta) {
            if (line == null)
                throw new IllegalArgumentException();

            Node node = search(line);

            if (node.line != null && node.line.number() == line.number()) {

                if (node.times == -delta) {
                    remove(node);
                    return;
                }

                while (node != null) {
                    node.times += delta;
                    node = node.up;
                }
                return;
            }

            int towerHeight = -1;
            float randNum = 1;
            Node down = null;
            Node newNode = null;

            while (randNum > 0.5) {

                newNode = new Node(line, delta);
                towerHeight += 1;
                if (towerHeight >= hight) {
                    addLevel();
                }

                down = insertAfterAbove(node, down, newNode);

                // previous node in the upper level
                if (searchPath.size() > 0)
                    node = searchPath.remove(searchPath.size() - 1);
                else
                    node = start;

                randNum = random.nextFloat(1);
            }
            size++;
            return;
        }

        // public Integer get(Line line) {
        // if (line == null)
        // throw new IllegalArgumentException();

        // Node node = search(line);

        // if (node != null && line.number() == node.line.number())
        // return node.times;

        // return null;
        // }

        private void remove(Node node) {

            while (node != null) {
                node.prev.next = node.next;
                node.next.prev = node.prev;

                if (node.down != null)
                    node.down.up = null;
                node.down = null;

                node = node.up;
            }
            size--;
            return;
        }

        public int size() {
            return size;
        }

        // -----------------------------[Iterators]------------------------
        private class NodesIterator implements Iterator<Node> {
            Node currsor;

            NodesIterator() {
                currsor = start;
                // going to the first row (S0)
                while (currsor.down != null) {
                    currsor = currsor.down;
                }

                currsor = currsor.next;
            }

            NodesIterator(Node startAt) {
                currsor = startAt;
            }

            @Override
            public boolean hasNext() {
                return currsor.line != null;
            }

            @Override
            public Node next() {
                if (!hasNext())
                    throw new NoSuchElementException();

                Node current = currsor;
                currsor = currsor.next;
                return current;
            }
        }

        public Iterator<Node> nodes() {
            return new NodesIterator();
        }

        public Iterator<Node> nodes(Line line) {
            Node startAt = search(line);
            if (startAt.line != null && line.number() == startAt.line.number())
                return new NodesIterator(startAt);

            else {
                return new NodesIterator(startAt.next);
            }
        }

    }
}
