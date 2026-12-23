package mygit.DataStructures;

import mygit.Exception.InvalidIndexException;

public class MyPriorityQueue<T extends Comparable<T>> {

    private final MyArrayList<T> heap = new MyArrayList<>();

    public void add(T item) {
        heap.add(item);
        upHeap(heap.size() - 1);
    }

    public T max() {
        if (heap.isEmpty()) {
            throw new InvalidIndexException("Queue is empty");
        }
        return heap.get(0);
    }

    public T removeMax() {
        if (heap.isEmpty()) {
            throw new InvalidIndexException("Queue is empty");
        }
        T top = heap.get(0);
        T last = heap.removeAt(heap.size() - 1);
        if (!heap.isEmpty()) {
            heap.set(0, last);
            downHeap(0);
        }
        return top;
    }

    private void upHeap(int i) {
        while (i > 0 && heap.get(i).compareTo(heap.get(parent(i))) > 0) {
            swap(i, parent(i));
            i = parent(i);
        }
    }

    private void downHeap(int i) {
        int n = heap.size();
        while (true) {
            int largest = i;
            int l = left(i);
            int r = right(i);

            if (l < n && heap.get(l).compareTo(heap.get(largest)) > 0) {
                largest = l;
            }
            if (r < n && heap.get(r).compareTo(heap.get(largest)) > 0) {
                largest = r;
            }
            if (largest == i) {
                return;
            }
            swap(i, largest);
            i = largest;
        }
    }

    private void swap(int i, int j) {
        T tmp = heap.get(i);
        heap.set(i, heap.get(j));
        heap.set(j, tmp);
    }

    private static int parent(int i) {
        return (i - 1) / 2;
    }

    private static int left(int i) {
        return 2 * i + 1;
    }

    private static int right(int i) {
        return 2 * i + 2;
    }

    public int size() {
        return heap.size();
    }

    public boolean isEmpty() {
        return heap.isEmpty();
    }
}