package search;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * YOUR CLASS (part A): a value for every word. The exact behaviour and the time target of
 * every method are written in WordMap. Design the fields and the helper classes yourself.
 */
public class FastWordMap<V> implements WordMap<V> {

    //--------------------------------------------[inner class]------------------------------------------------
    private static class Node<V>{
        private String word; //key
        private V value;
        private Node<V> next;

        public Node(String word, V value){
            this.word = word;
            this.value = value;
            next = null;
        }
    }
    //---------------------------------------------[helper methods]--------------------------------------------------
    private int hash(String key){
        int result = 0;
        for(int i = 0; i < key.length(); i++){
            char c = key.charAt(i);
            result = result * 33 + c;
        }

        return result;
    }

    private int compressor(int hash){

        return (hash & 0x7fffffff) % length;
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

    private void loadFactor(){
        if(((double) size / (double) length) <= 0.5)
            return;
        resize();
    }

    @SuppressWarnings("unchecked")
    private void resize(){

        length = length * 2;               // compressor now uses the new size
        Node<V>[] newTable = (Node<V>[]) new Node[length];
        Node<V> node;
        Node<V> nextNode;
        int index;

        for(int i = 0; i < table.length; i++){
            node = table[i];

            while(node != null){
                nextNode = node.next;
                node.next = null;
                index = compressor(hash(node.word));

                if(newTable[index] == null){
                    newTable[index] = node;
                }
                else{
                    Node<V> extantNode = newTable[index];
                    while(extantNode.next != null){
                        extantNode = extantNode.next;
                    }
                    extantNode.next = node;
                }

                node = nextNode;
            }
        }

        table = newTable;
    }

    //---------------------------------------------------------------------------------------------------------------------
    private int length;
    private Node<V>[] table;
    private int size;


    public FastWordMap(int initialLength) {
        length = initialLength;
        table = (Node<V>[]) new Node[length];
    }

    @Override
    public V get(String word) {

        isValid(word);
        int index = compressor(hash(word));
        Node<V> node = table[index];

        if(node == null)
            return null;

        if(node.word.equals(word))
            return node.value;

        Node<V> nextNode = node.next;
        while(nextNode != null){
            if(nextNode.word.equals(word))
                return nextNode.value;

            nextNode = nextNode.next;
        }
        return null;
    }

    @Override
    public V put(String word, V value) {
       
        isValid(word);
        int index = compressor(hash(word));
        Node<V> node = table[index];
        Node<V> nextNode = null;
        V oldValue;

        if(node == null){
            Node<V> newNode = new Node<>(word, value);
            table[index] = newNode;
            size++;
            loadFactor();
            return null;
        }

        if(node.word.equals(word)){
            oldValue = node.value;
            node.value = value;
            return oldValue;
        }

        while(node.next != null){
            nextNode = node.next;
            if(nextNode.word.equals(word)){
                oldValue = nextNode.value;
                nextNode.value = value;
                return oldValue;
            }
            node = nextNode;
        }

        Node<V> newNode = new Node<>(word, value);
        node.next = newNode;
        size++;
        loadFactor();
        return null;

    }

    @Override
    public V remove(String word) {

        isValid(word);
        int index = compressor(hash(word));
        Node<V> node = table[index];
        Node<V> nextNode;

        if(node == null)
            return null;

        if(node.word.equals(word)){
            V oldValue = node.value;
            nextNode = node.next;
            table[index] = nextNode;
            size--;
            return oldValue;
        }

        nextNode = node.next;
        while(nextNode != null){
            if(nextNode.word.equals(word)){
                V oldValue = nextNode.value;
                node.next = nextNode.next;
                size--;
                return oldValue;
            }
            node = nextNode;
            nextNode = nextNode.next;
        }
        return null;
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public Iterator<String> words() {
        return new WordIterator();
    }

    /** Gives every word of the map once. */
    private class WordIterator implements Iterator<String> {

        private int index;
        private int returned;
        Node<V> current;
        Node<V> nextNode = null;

        WordIterator() {
            index = -1;
            returned = 0;
            current = null;
        }

        @Override
        public boolean hasNext() {
            return returned < size;
        }

        @Override
        public String next() {
            if(!hasNext())
                throw new NoSuchElementException("no more nodes");

            while(nextNode != null){
                    String key = nextNode.word;
                    nextNode = nextNode.next;
                    returned++;
                    return key;
            }
            while(current == null){        
                index++;
                current = table[index];
            }

            returned++;
            nextNode = current.next;
            String key = current.word;
            current = null;
            return key;


        }
    }

    private class IterableKeys implements Iterable<String> {

        @Override
        public Iterator<String> iterator() {
            return new WordIterator();
        }    
    }

    public Iterable<String> keySet(){
        return new IterableKeys();
    }
}
