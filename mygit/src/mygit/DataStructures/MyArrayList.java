package mygit.DataStructures;

import mygit.Exception.InvalidIndexException;

import java.util.Objects;

public class MyArrayList<T> {
    private static final int DEFAULT_CAPACITY = 10;
    private Object[] arr;
    private int size;

    public MyArrayList() {
        this(DEFAULT_CAPACITY);
    }

    public MyArrayList(int capacity) {
        if (capacity < 1) {
            capacity = DEFAULT_CAPACITY;
        }
        this.arr = new Object[capacity];
        this.size = 0;
    }

    public void add(T data) {
        if (size == arr.length)
            resize();
        arr[size] = data;
        size++;
    }

    public void add(int index, T data) {
        if (index < 0 || index > size)
            throw new InvalidIndexException("Index " + index + " is out of range");
        if (size == arr.length)
            resize();
        for (int i = size; i > index; i--) {
            arr[i] = arr[i - 1];
        }
        arr[index] = data;
        size++;
    }

    public T get(int index) {
        checkIndex(index);
        return (T) arr[index];
    }

    @SuppressWarnings("unchecked")
    public T set(int index, T data) {
        checkIndex(index);
        T old = (T) arr[index];
        arr[index] = data;
        return old;
    }

    @SuppressWarnings("unchecked")
    public T removeAt(int index) {
        checkIndex(index);
        T removed = (T) arr[index];
        for (int i = index; i < size - 1; i++) {
            arr[i] = arr[i + 1];
        }
        size--;
        arr[size] = null;
        return removed;
    }

    public int indexOf(Object data) {
        for (int i = 0; i < size; i++) {
            Object current = arr[i];
            if (Objects.equals(current, data))
                return i;
        }
        return -1;
    }

    public boolean contains(Object item) {
        return indexOf(item) != -1;
    }

    private void resize() {
        Object[] bigger = new Object[arr.length * 2];
        for (int i = 0; i < size; i++) {
            bigger[i] = arr[i];
        }
        arr = bigger;
    }

    public void swap(int i, int j) {
        Object temp = arr[i];
        arr[i] = arr[j];
        arr[j] = temp;
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= size) {
            throw new InvalidIndexException("Index " + index + " is out of range");
        }
    }

    public void clear() {
        for (int i = 0; i < size; i++) {
            arr[i] = null;
        }
        size = 0;
    }

    public int size() {
        return size;
    }
     public boolean isEmpty(){
        return size == 0;
     }
}
