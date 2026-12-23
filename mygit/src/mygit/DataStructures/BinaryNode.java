package mygit.DataStructures;

public class BinaryNode<K extends Comparable<K>,V>{
    private final K key;
    private V value;
    private BinaryNode<K, V> left;
    private BinaryNode<K, V> right;
    private int height ;

    BinaryNode(K key, V value) {
        this.key = key;
        this.value = value;
        this.height = 1;
    }

    public K getKey() {
        return key;
    }

    public V getValue() {
        return value;
    }

    public void setValue(V value) {
        this.value = value;
    }

    public BinaryNode<K, V> getLeft() {
        return left;
    }

    public void setLeft(BinaryNode<K, V> left) {
        this.left = left;
    }

    public BinaryNode<K, V> getRight() {
        return right;
    }

    public void setRight(BinaryNode<K, V> right) {
        this.right = right;
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = height;
    }
}
