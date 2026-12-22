package ds;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * General tree on a linked structure (Goodrich 8.3.3).
 *
 * Rules (checked by SelfCheck):
 *  - addChild adds the new position as the LAST child of p;
 *  - remove(p) is allowed only if p has at most one child: that child takes p's place
 *    (same place among p's siblings; if p was the root, the child becomes the root);
 *    otherwise IllegalArgumentException. A removed position is no longer valid.
 *  - Time: root, parent, numChildren, isRoot, size, set, addRoot, addChild, remove: O(1);
 *    children(p): O(number of children); depth(p): O(depth);
 *    height(p): O(size of the subtree); every traversal: O(n) in total.
 *  - NO RECURSION in depth, height and the traversals: a tree may be 100 000 levels deep.
 *
 * You may use DynamicArray and LinkedPositionalList; java.util collections are not allowed.
 */
public class LinkedTree<E> implements Tree<E> {

    // TODO: your own fields, nested classes and private helper methods (no java.util collections).

    public LinkedTree() {
        // TODO: initialise your fields
    }

    // ------------------------------------------------------------ queries

    @Override
    public Position<E> root() {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Position<E> parent(Position<E> p) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Iterable<Position<E>> children(Position<E> p) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public int numChildren(Position<E> p) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public boolean isInternal(Position<E> p) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public boolean isExternal(Position<E> p) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public boolean isRoot(Position<E> p) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public int size() {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public boolean isEmpty() {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    /** True if p is a valid position of this tree (never throws). */
    public boolean contains(Position<E> p) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public int depth(Position<E> p) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public int height(Position<E> p) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    // ------------------------------------------------------------ updates

    /** Adds the root of an empty tree. @throws IllegalStateException if it has a root */
    public Position<E> addRoot(E e) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    /** Adds e as the last child of p and returns its position. */
    public Position<E> addChild(Position<E> p, E e) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    /** Replaces the element at p and returns the old element. */
    public E set(Position<E> p, E e) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    /**
     * Removes p, which must have at most one child; that child takes p's place.
     * @throws IllegalArgumentException if p has two or more children
     */
    public E remove(Position<E> p) {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    // -------------------------------------------------------- traversals (no recursion)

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

    @Override
    public Iterable<Position<E>> postorder() {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    public Iterable<Position<E>> breadthFirst() {
        // TODO
        throw new UnsupportedOperationException("not implemented yet");
    }
}
