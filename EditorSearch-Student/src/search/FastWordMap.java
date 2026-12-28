package search;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * YOUR CLASS (part A): a value for every word. The exact behaviour and the time
 * target of
 * every method are written in WordMap. Design the fields and the helper classes
 * yourself.
 */
public class FastWordMap<V> implements WordMap<V> {

    // --------------------------------------------[inner-class]------------------------------------------------
    private class Node {
        private String word; // key
        private V value;
        private Node next;

        public Node(String word, V value) {
            this.word = word;
            this.value = value;
            next = null;
        }
    }

    // ---------------------------------------------[helper-methods]--------------------------------------------------
    private long hash(String key) {
        long result = 0;
        for (int i = 0; i < key.length(); i++) {
            result = result * 33 + key.charAt(i);
        }
        return result;
    }

    private int compressor(long hash) {
        return (int) Math.floorMod(hash, (long) length);
    }

    private void isValid(String word) {
        if (word == null || word.isEmpty())
            throw new IllegalArgumentException("invalid word");
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9');
            if (!ok) {
                throw new IllegalArgumentException("invalid word");
            }
        }
    }

    private void loadFactor() {
        if (size < length * 0.5)
            return;
        resize();
    }

    private void resize() {

        FastWordMap<V> newMap = new FastWordMap<>(length * 2);
        for (Node node : nodeSet()) {
            newMap.put(node.word, node.value);
        }

        this.length = newMap.length;
        this.size = newMap.size;
        this.table = newMap.table;

        newMap = null;
    }

    private Node search(int index, String key) {
        Node node = table[index];

        if (node == null) {
            return null;
        }

        while (node != null) {
            if (node.word.equals(key))
                return node;

            node = node.next;
        }
        return null;
    }

    // ---------------------------------------------------------------------------------------------------------------------
    private int length;
    private Node[] table;
    private int size;

    public FastWordMap() {
        this(100);
    }

    @SuppressWarnings("unchecked")
    public FastWordMap(int initialLength) {
        length = initialLength;
        table = (Node[]) new FastWordMap<?>.Node[length];
    }

    @Override
    public V get(String word) {

        isValid(word);
        int index = compressor(hash(word));
        Node node = search(index, word);

        if (node == null)
            return null;

        return node.value;
    }

    @Override
    public V put(String word, V value) {

        isValid(word);
        if (value == null)
            throw new IllegalArgumentException("invalid value");

        int index = compressor(hash(word));
        Node node = search(index, word);

        if (node != null) {
            V oldValue = node.value;
            node.value = value;
            return oldValue;
        }

        if (table[index] == null) {
            node = new Node(word, value);
            table[index] = node;
        } else {
            node = new Node(word, value);
            node.next = table[index];
            table[index] = node;
        }
        size++;
        loadFactor();
        return null;
    }

    @Override
    public V remove(String word) {

        isValid(word);
        int index = compressor(hash(word));
        Node node = table[index];
        Node prevNode = null;

        while (node != null) {
            if (node.word.equals(word))
                break;

            prevNode = node;
            node = node.next;
        }
        if (node == null)
            return null;

        if (prevNode == null) {
            table[index] = node.next;
        } else if (node.next == null) {
            prevNode.next = null;
        } else {
            prevNode.next = node.next;
        }

        size--;
        return node.value;
    }

    @Override
    public int size() {
        return size;
    }

    // -------------------------------------[Itrators]---------------------------
    private class NodeIterator implements Iterator<Node> {
        int index;
        Node node;

        public NodeIterator() {
            index = 0;
            findNonEmptyCell();
        }

        @Override
        public boolean hasNext() {
            return index < length;
        }

        @Override
        public Node next() {
            if (!hasNext())
                throw new NoSuchElementException();

            Node prev = node;
            if (node.next != null) {
                node = node.next;
                return prev;
            }

            index++;
            findNonEmptyCell();
            return prev;
        }

        private void findNonEmptyCell() {
            for (; index < length; index++) {
                node = table[index];
                if (node == null)
                    continue;

                break;
            }
        }
    }

    /** Gives every word of the map once. */
    private class WordIterator implements Iterator<String> {
        NodeIterator nodeIterator = new NodeIterator();

        @Override
        public boolean hasNext() {
            return nodeIterator.hasNext();
        }

        @Override
        public String next() {
            return nodeIterator.next().word;
        }
    }

    private class IterableNods implements Iterable<Node> {
        @Override
        public Iterator<Node> iterator() {
            return new NodeIterator();
        }
    }

    @Override
    public Iterator<String> words() {
        return new WordIterator();
    }

    // for risize.
    private Iterable<Node> nodeSet() {
        return new IterableNods();
    }

}
