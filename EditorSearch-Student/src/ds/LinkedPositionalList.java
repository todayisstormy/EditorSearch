package ds;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Positional list on a doubly linked list with two sentinel nodes (header and trailer).
 * Every node knows the list it belongs to (owner). A removed node has owner == null.
 */
public class LinkedPositionalList<E> implements PositionalList<E> {

    /** One node of the list. The node itself is the Position given to the user. */
    private static class Node<E> implements Position<E> {
        private E element;
        private Node<E> prev;
        private Node<E> next;
        private LinkedPositionalList<E> owner;   // null after the node is removed

        Node(E element, Node<E> prev, Node<E> next, LinkedPositionalList<E> owner) {
            this.element = element;
            this.prev = prev;
            this.next = next;
            this.owner = owner;
        }

        @Override
        public E getElement() {
            if (owner == null) {
                throw new IllegalStateException("this position is no longer valid");
            }
            return element;
        }
    }

    private final Node<E> header;    // sentinel before the first element
    private final Node<E> trailer;   // sentinel after the last element
    private int size;
    private int modCount;            // part E: +1 on every add, remove, split and append

    public LinkedPositionalList() {
        header = new Node<>(null, null, null, this);
        trailer = new Node<>(null, header, null, this);
        header.next = trailer;
        size = 0;
    }

    // ------------------------------------------------------------ helpers

    /**
     * Returns the node of p if p is a valid position of this list.
     * @throws IllegalArgumentException if p was removed, is a sentinel, is null
     *         or belongs to another list
     */
    @SuppressWarnings("unchecked")
    private Node<E> validate(Position<E> p) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    /** Returns the node as a Position, or null if it is a sentinel. */
    private Position<E> position(Node<E> node) {
        return (node == header || node == trailer) ? null : node;
    }

    /** Creates a node for e between pred and succ and returns it. */
    private Position<E> addBetween(E e, Node<E> pred, Node<E> succ) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    // ------------------------------------------------------------ queries

    @Override
    public int size() {
        return size;
    }

    @Override
    public boolean isEmpty() {
        return size == 0;
    }

    @Override
    public Position<E> first() {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Position<E> last() {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Position<E> before(Position<E> p) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Position<E> after(Position<E> p) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public boolean contains(Position<E> p) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    // ------------------------------------------------------------ updates

    @Override
    public Position<E> addFirst(E e) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Position<E> addLast(E e) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Position<E> addBefore(Position<E> p, E e) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Position<E> addAfter(Position<E> p, E e) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public E set(Position<E> p, E e) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public E remove(Position<E> p) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public PositionalList<E> splitAfter(Position<E> p) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public void appendAll(PositionalList<E> other) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    // ------------------------------------------------------------ iteration

    @Override
    public Iterator<E> iterator() {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Iterable<Position<E>> positions() {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    /** Walks the positions from first to last; remove() removes the last one returned. */
    private class PositionIterator implements Iterator<Position<E>> {
        private Node<E> cursor = header.next;   // node that next() will return
        private Node<E> recent = null;          // node returned by the last next()
        private int expectedModCount = modCount;

        /** Part E (optional): fail-fast check. */
        private void checkForChanges() {
            // TODO (optional, part E): throw ConcurrentModificationException if the list changed
        }

        @Override
        public boolean hasNext() {
            // TODO
            throw new UnsupportedOperationException("not implemented yet");
        }

        @Override
        public Position<E> next() {
            // TODO
            throw new UnsupportedOperationException("not implemented yet");
        }

        @Override
        public void remove() {
            // TODO
            throw new UnsupportedOperationException("not implemented yet");
        }
    }

    /** Same walk as PositionIterator, but returns the elements. */
    private class ElementIterator implements Iterator<E> {
        private final Iterator<Position<E>> walk = new PositionIterator();

        @Override
        public boolean hasNext() {
            return walk.hasNext();
        }

        @Override
        public E next() {
            return walk.next().getElement();
        }

        @Override
        public void remove() {
            walk.remove();
        }
    }
}
