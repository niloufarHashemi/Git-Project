package mygit.DataStructures;

import mygit.Exception.InvalidIndexException;

public class MyLinkedList<T> {
    private DoublyNode<T> head;
    private DoublyNode<T> tail;
    private DoublyNode<T> currentCommit;
    private int size;

    public MyLinkedList() {
        this.head = null;
        this.size = 0;
    }

    public void addLast(T data){
        DoublyNode<T> node = new DoublyNode<>(data);
        if (tail == null) {
            head = node;
            tail = node;
        } else {
            node.prev = tail;
            tail.next = node;
            tail = node;
        }
        size++;
    }

    public void addFirst(T value) {
        DoublyNode<T> node = new DoublyNode<>(value);
        if (head == null) {
            head = node;
            tail = node;
        } else {
            node.next = head;
            head.prev = node;
            head = node;
        }
        size++;
    }

    private DoublyNode<T> nodeAt(int index) {
        if (index < 0 || index >= size) {
            throw new InvalidIndexException("Index " + index + " is out of range");
        }
        DoublyNode<T> current;
        if (index < size / 2) {
            current = head;
            for (int i = 0; i < index; i++) {
                current = current.next;
            }
        } else {
            current = tail;
            for (int i = size - 1; i > index; i--) {
                current = current.prev;
            }
        }
        return current;
    }

    public T get(int index) {
        return nodeAt(index).data;
    }

    public T removeLast() {
        if (tail == null) {
            throw new InvalidIndexException("List is empty");
        }
        T data = tail.data;
        tail = tail.prev;
        if (tail == null)
            head = null;
        else
            tail.next = null;
        size--;
        return data;
    }

    public T removeFirst() {
        if (head == null) {
            throw new InvalidIndexException("List is empty");
        }
        T data = head.data;
        head = head.next;
        if (head == null)
            tail = null;
        else
            head.prev = null;
        size--;
        return data;
    }

    public void Backward(){
        Backward(tail);
    }

    public void Backward(DoublyNode<T> start){
        currentCommit = start;
    }

    public T traverseBackward(){
        if (currentCommit == null) {
            throw new InvalidIndexException("No more elements");
        }
        T data = currentCommit.data;
        currentCommit = currentCommit.prev;
        return data;
    }

    public void clear() {
        head = null;
        tail = null;
        size = 0;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty(){
        return size == 0;
    }

    public T getHead() {
        if (head == null)
            throw new InvalidIndexException("List is empty");
        return head.data;
    }

    public T getTail(){
        if (tail == null)
            throw new InvalidIndexException("List is empty");
        return tail.data;
    }
}
