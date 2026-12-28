package stats;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;
import ds.DynamicArray;

public class LiveWordStats implements WordStats {

    private class Node {
        private Character character;
        private Node parent;
        private int index;
        private int childCount;
        private Entry entry;
        private Node[] children;

        public Node(Character letter, Node parentNode, int index) {
            character = letter;
            children = new Node[36];
            entry = null;
            parent = parentNode;
            this.index = index;
            childCount = 0;
        }

    }

    private class Entry {
        private int count;
        private String text;
        private int heapIndex;
        private int mainIndex;

        public Entry(String word) {
            count = 1;
            heapIndex = -1;
            mainIndex = -1;
            text = word;
        }
    }

    private int size;
    private int total;
    private Node root;
    private HeapTree heap;
    private int modCount;

    public LiveWordStats() {
        size = 0;
        total = 0;
        modCount = 0;
        root = new Node(null, null, -1);
        heap = new HeapTree();
    }

    // -----------------------helper method-----------------
    private int indexOf(char c) {
        if (c >= '0' && c <= '9') {
            return c - '0'; // '0' -> 0 ... '9' -> 9
        }
        return c - 'a' + 10; // 'a' -> 10 ... 'z' -> 35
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

    private boolean before(Entry first, Entry second) {
        if (first.count > second.count)
            return true;
        if (first.count == second.count) {
            if (first.text.compareTo(second.text) < 0)
                return true;
        }
        return false;
    }

    private void cutBranch(Node node) {
        while (node != root && node.childCount == 0 && node.entry == null) {
            Node parent = node.parent;
            parent.children[node.index] = null;
            parent.childCount--;
            node = parent;
        }
    }

    // ---------------------------------------------------------------------------------------------------

    @Override
    public void add(String word) {
        isValid(word);
        Node node = root;
        int index;

        for (int i = 0; i < word.length(); i++) {
            char letter = word.charAt(i);
            index = indexOf(letter);

            if (node.children[index] == null) {
                Node newNode = new Node(letter, node, index);

                node.children[index] = newNode;
                node.childCount++;
                node = newNode;
            } else {
                node = node.children[index];
            }

            if (i == word.length() - 1) {
                if (node.entry != null) {
                    node.entry.count++;
                    heap.upHeap(node.entry.heapIndex);
                } else {
                    Entry newEntry = new Entry(word);
                    node.entry = newEntry;
                    heap.add(newEntry);
                    size++;
                }
            }
        }
        modCount++;
        total++;
    }

    @Override
    public void remove(String word) {
        isValid(word);
        Node node = root;
        for (int i = 0; i < word.length(); i++) {

            char letter = word.charAt(i);
            int index = indexOf(letter);
            if (node.children[index] == null)
                throw new NoSuchElementException("doesn't exist");

            node = node.children[index];

            if (i == word.length() - 1) {
                if (node.entry == null)
                    throw new NoSuchElementException("doesn't exist");

                node.entry.count--;
                if (node.entry.count == 0) {
                    heap.remove(node.entry.heapIndex);
                    node.entry = null;
                    size--;
                    cutBranch(node);

                } else {

                    heap.downHeap(node.entry.heapIndex);
                }
                modCount++;
                total--;
            }

        }
    }

    @Override
    public int count(String word) {
        isValid(word);
        Node node = root;
        for (int i = 0; i < word.length(); i++) {
            char letter = word.charAt(i);
            int index = indexOf(letter);
            if (node.children[index] == null)
                break;

            node = node.children[index];

            if (i == word.length() - 1) {
                if (node.entry == null)
                    break;

                return node.entry.count;
            }
        }
        return 0;
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public int total() {
        return total;
    }

    @Override
    public Iterator<WordCount> iterator() {
        return new OrderIterator();
    }

    private class OrderIterator implements Iterator<WordCount> {
        HeapTree candidatesHeap;
        private int expectedModCount = modCount;

        OrderIterator() {
            candidatesHeap = new HeapTree();
            if (heap.size() > 0) {
                Entry newEntry = new Entry(heap.data.get(0).text);
                newEntry.count = heap.data.get(0).count;
                newEntry.mainIndex = 0;

                candidatesHeap.add(newEntry);
            }
        }

        @Override
        public boolean hasNext() {
            if (candidatesHeap.size() > 0)
                return true;
            else
                return false;
        }

        @Override
        public WordCount next() {
            if (expectedModCount != modCount)
                throw new ConcurrentModificationException();
            if (!hasNext())
                throw new NoSuchElementException("no more elements");
            Entry entry = candidatesHeap.data.get(0);
            WordCount wordCount = new WordCount(entry.text, entry.count);
            int mainIndex = entry.mainIndex;
            candidatesHeap.remove(0);

            int leftChildIndex = 2 * mainIndex + 1;
            int rightChildIndex = 2 * mainIndex + 2;

            if (leftChildIndex < heap.size()) {
                Entry leftChild = new Entry(heap.data.get(leftChildIndex).text);
                leftChild.count = heap.data.get(leftChildIndex).count;
                leftChild.mainIndex = leftChildIndex;
                candidatesHeap.add(leftChild);
            }

            if (rightChildIndex < heap.size()) {
                Entry rightChild = new Entry(heap.data.get(rightChildIndex).text);
                rightChild.count = heap.data.get(rightChildIndex).count;
                rightChild.mainIndex = rightChildIndex;
                candidatesHeap.add(rightChild);
            }

            return wordCount;
        }
    }

    // ------------------------------HeapTree---------------------------
    private class HeapTree {
        private DynamicArray<Entry> data;

        public HeapTree() {
            data = new DynamicArray<>();
        }

        public void add(Entry entry) {
            data.addLast(entry);
            entry.heapIndex = data.size() - 1;
            upHeap(data.size() - 1);
        }

        public void upHeap(int index) {
            while (index > 0) {
                int parentIndex = (index - 1) / 2;

                if (!before(data.get(index), data.get(parentIndex)))
                    break;

                swap(index, parentIndex);
                index = parentIndex;
            }
        }

        public void downHeap(int index) {
            int size = data.size();
            while (2 * index + 1 < size) {
                int leftChildIndex = 2 * index + 1;
                int rightChildIndex = 2 * index + 2;
                int best = index;

                if (before(data.get(leftChildIndex), data.get(best))) {
                    best = leftChildIndex;
                }
                if (rightChildIndex < size && before(data.get(rightChildIndex), data.get(best))) {
                    best = rightChildIndex;
                }
                if (best == index)
                    break;

                swap(index, best);
                index = best;
            }
        }

        private void swap(int index1, int index2) {
            Entry temp = data.get(index1);
            data.set(index1, data.get(index2));
            data.set(index2, temp);
            data.get(index1).heapIndex = index1;
            data.get(index2).heapIndex = index2;
        }

        public void remove(int index) {
            int lastIndex = data.size() - 1;
            if (index != lastIndex) {
                swap(index, lastIndex);
                data.remove(lastIndex);

                upHeap(index);
                downHeap(index);
            } else {
                data.remove(lastIndex);
            }
        }

        public int size() {
            return data.size();
        }
    }

}
