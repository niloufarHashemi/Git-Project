package mygit.DataStructures;

public class AVLTree<K extends Comparable<K>, V> {
    private BinaryNode<K, V> root;
    private int size;

    public int height() {
        return height(root);
    }

    public void put(K key, V value) {
        root = insert(root, key, value);
    }

    public V get(K key) {
        BinaryNode<K, V> current = root;
        while (current != null) {
            int cmp = key.compareTo(current.getKey());
            if (cmp == 0)
                return current.getValue();
            current = cmp < 0 ? current.getLeft() : current.getRight();
        }
        return null;
    }

    public boolean search(K key) {
        BinaryNode<K, V> current = root;
        while (current != null) {
            int cmp = key.compareTo(current.getKey());
            if (cmp == 0) {
                return true;
            }
            current = cmp < 0 ? current.getLeft() : current.getRight();
        }
        return false;
    }

    public boolean remove(K key) {
        int before = size;
        root = delete(root, key);
        return size < before;
    }

    public MyArrayList<K> keys() {
        MyArrayList<K> result = new MyArrayList<>();
        collectKeys(root, result);
        return result;
    }

    public MyArrayList<V> values() {
        MyArrayList<V> result = new MyArrayList<>();
        collectValues(root, result);
        return result;
    }

    public void clear() {
        root = null;
        size = 0;
    }

    private BinaryNode<K, V> insert(BinaryNode<K, V> node, K key, V value) {
        if (node == null) {
            size++;
            return new BinaryNode<>(key, value);
        }
        int cmp = key.compareTo(node.getKey());
        if (cmp < 0) {
            node.setLeft(insert(node.getLeft(), key, value));
        } else if (cmp > 0) {
            node.setRight(insert(node.getRight(), key, value));
        } else {
            node.setValue(value);
            return node;
        }
        return rebalance(node);
    }

    private BinaryNode<K, V> rebalance(BinaryNode<K, V> binaryNode) {
        updateHeight(binaryNode);
        int bf = balanceFactor(binaryNode);

        if (bf > 1) {
            if (balanceFactor(binaryNode.getLeft()) < 0) {
                binaryNode.setLeft(rotateLeft(binaryNode.getLeft()));
            }
            return rotateRight(binaryNode);
        }
        if (bf < -1) {
            if (balanceFactor(binaryNode.getRight()) > 0) {
                binaryNode.setRight(rotateRight(binaryNode.getRight()));
            }
            return rotateLeft(binaryNode);
        }
        return binaryNode;
    }

    private void updateHeight(BinaryNode<K, V> binaryNode) {
        int left = height(binaryNode.getLeft());
        int right = height(binaryNode.getRight());
        binaryNode.setHeight((Math.max(left, right)) + 1);
    }

    private int balanceFactor(BinaryNode<K, V> binaryNode) {
        return binaryNode == null ? 0 : height(binaryNode.getLeft()) - height(binaryNode.getRight());
    }

    private BinaryNode<K, V> rotateLeft(BinaryNode<K, V> oldRoot) {
        BinaryNode<K, V> newRoot = oldRoot.getRight();
        BinaryNode<K, V> leftSubtree = newRoot.getLeft();

        newRoot.setLeft(oldRoot);
        oldRoot.setRight(leftSubtree);

        updateHeight(oldRoot);
        updateHeight(newRoot);
        return newRoot;
    }

    private BinaryNode<K, V> rotateRight(BinaryNode<K, V> oldRoot) {
        BinaryNode<K, V> newRoot = oldRoot.getLeft();
        BinaryNode<K, V> rightSubtree = newRoot.getRight();
        newRoot.setRight(oldRoot);
        oldRoot.setLeft(rightSubtree);
        updateHeight(oldRoot);
        updateHeight(newRoot);
        return newRoot;
    }

    private BinaryNode<K, V> delete(BinaryNode<K, V> binaryNode, K key) {
        if (binaryNode == null)
            return null;

        int cmp = key.compareTo(binaryNode.getKey());
        if (cmp < 0) {
            binaryNode.setLeft(delete(binaryNode.getLeft(), key));
        } else if (cmp > 0) {
            binaryNode.setRight(delete(binaryNode.getRight(), key));
        } else {
            if (binaryNode.getLeft() == null || binaryNode.getRight() == null) {
                size--;
                return binaryNode.getLeft() != null ? binaryNode.getLeft() : binaryNode.getRight();
            }
            BinaryNode<K, V> successor = minNode(binaryNode.getRight());
            BinaryNode<K, V> replacement = new BinaryNode<>(successor.getKey(), successor.getValue());
            replacement.setLeft(binaryNode.getLeft());
            replacement.setRight(delete(binaryNode.getRight(), successor.getKey()));
            binaryNode = replacement;
        }
        return rebalance(binaryNode);
    }

    private BinaryNode<K, V> minNode(BinaryNode<K, V> binaryNode) {
        while (binaryNode.getLeft() != null) {
            binaryNode = binaryNode.getLeft();
        }
        return binaryNode;
    }

    private void collectKeys(BinaryNode<K, V> binaryNode, MyArrayList<K> out) {
        if (binaryNode == null)
            return;

        collectKeys(binaryNode.getLeft(), out);
        out.add(binaryNode.getKey());
        collectKeys(binaryNode.getRight(), out);
    }

    private void collectValues(BinaryNode<K, V> binaryNode, MyArrayList<V> out) {
        if (binaryNode == null)
            return;

        collectValues(binaryNode.getLeft(), out);
        out.add(binaryNode.getValue());
        collectValues(binaryNode.getRight(), out);
    }

    private int height(BinaryNode<K, V> binaryNode) {
        return binaryNode == null ? 0 : binaryNode.getHeight();
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }
}