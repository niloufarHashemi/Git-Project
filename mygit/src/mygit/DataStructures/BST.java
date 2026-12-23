package mygit.DataStructures;

public class BST<K extends Comparable<K>, V> {

    private BinaryNode<K, V> root;
    private int size;

    public void put(K key, V value) {
        if (root == null) {
            root = new BinaryNode<>(key, value);
            size++;
            return;
        }
        BinaryNode<K, V> current = root;
        while (true) {
            int cmp = key.compareTo(current.getKey());
            if (cmp == 0) {
                current.setValue(value);
                return;
            }
            else if (cmp < 0) {
                if (current.getLeft() == null) {
                    current.setLeft(new BinaryNode<>(key, value));
                    size++;
                    return;
                }
                current = current.getLeft();
            }
            else {
                if (current.getRight() == null) {
                    current.setRight(new BinaryNode<>(key, value));
                    size++;
                    return;
                }
                current = current.getRight();
            }
        }
    }

    public V get(K key) {
        BinaryNode<K, V> current = root;
        while (current != null) {
            int cmp = key.compareTo(current.getKey());
            if (cmp == 0)
                return current.getValue();
            if (cmp < 0)
                current = current.getLeft();
            else current = current.getRight();
        }
        return null;
    }

    public boolean search(K key) {
        BinaryNode<K, V> current = root;
        while (current != null) {
            int cmp = key.compareTo(current.getKey());
            if (cmp == 0)
                return true;
            if (cmp < 0)
                current = current.getLeft();
            else current = current.getRight();
        }
        return false;
    }

    public MyArrayList<V> values() {
        MyArrayList<V> result = new MyArrayList<>();
        MyArrayList<BinaryNode<K, V>> stack = new MyArrayList<>();
        BinaryNode<K, V> current = root;
        while (current != null || !stack.isEmpty()) {
            while (current != null) {
                stack.add(current);
                current = current.getRight();
            }
            current = stack.removeAt(stack.size() - 1);
            result.add(current.getValue());
            current = current.getRight();
        }
        return result;
    }

    public MyArrayList<K> keys() {
        MyArrayList<K> result = new MyArrayList<>();
        MyArrayList<BinaryNode<K, V>> stack = new MyArrayList<>();
        BinaryNode<K, V> current = root;
        while (current != null || !stack.isEmpty()) {
            while (current != null) {
                stack.add(current);
                current = current.getLeft();
            }
            current = stack.removeAt(stack.size() - 1);
            result.add(current.getKey());
            current = current.getRight();
        }
        return result;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }
}