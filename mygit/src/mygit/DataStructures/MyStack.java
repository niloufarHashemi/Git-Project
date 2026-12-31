
package mygit.DataStructures;

import mygit.Exception.InvalidIndexException;

public class MyStack<T> {

    private final MyArrayList<T> elements;

    public MyStack() {
        elements = new MyArrayList<>();
    }

    public void push(T data) {
        elements.add(data);
    }

    public T pop() {
        if (isEmpty())
            throw new InvalidIndexException("Stack is empty");
        return elements.removeAt(elements.size() - 1);
    }

    public T peek() {
        if (isEmpty())
            throw new InvalidIndexException("Stack is empty");
        return elements.get(elements.size() - 1);
    }

    public boolean isEmpty() {
        return elements.isEmpty();
    }

    public int size() {
        return elements.size();
    }

    public void clear() {
        elements.clear();
    }

    public T getFromBottom(int index) {
        if (index < 0 || index >= elements.size())
            throw new InvalidIndexException("Index " + index + " is out of range");
        return elements.get(index);
    }
}
