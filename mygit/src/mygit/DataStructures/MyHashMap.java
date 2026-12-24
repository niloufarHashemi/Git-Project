package mygit.DataStructures;

import java.util.Random;

public class MyHashMap<K,V> {
    private int capacity;
    private final int prime;
    private final long scale, shift;
    private final double MAX_LOAD_FACTOR = 0.75;

    private MapEntry<K, V>[] buckets;
    private int size;

    public MyHashMap() {
        this(16);
    }

    @SuppressWarnings("unchecked")
    public MyHashMap(int initialCapacity) {
        if (initialCapacity < 1) {
            initialCapacity = 16;
        }
        this.buckets = (MapEntry<K, V>[]) new MapEntry[initialCapacity];
        this.size = 0;
        this.prime = 1000000007;
        this.capacity = initialCapacity;
        Random random = new Random();
        scale = random.nextInt(prime - 1) + 1;
        shift = random.nextInt(prime);
    }

    private int hashValue(K key){
        long h = key.hashCode();
        long r = ((h * scale + shift) % prime + prime) % prime;
        return (int)(r % capacity);
    }

    public V put(K key, V value) {
        MapEntry<K, V> entry = findEntry(key);
        if (entry != null){
            V oldValue = entry.getValue();
            entry.setValue(value);
            return oldValue;
        }
        if ((size + 1.0) / capacity > MAX_LOAD_FACTOR) resize();

        int index = hashValue(key);
        MapEntry<K, V> newNode = new MapEntry<>(key, value, buckets[index]);
        buckets[index] = newNode;
        size++;
        return null;
    }

    public V get(K key) {
        MapEntry<K, V> mapEntry = findEntry(key);
        if (mapEntry != null)
            return mapEntry.getValue();
        return null;
    }

    public V remove(K key) {
        int index = hashValue(key);
        MapEntry<K, V> current = buckets[index];
        MapEntry<K, V> previous = null;
        while (current != null) {
            if (current.getKey().equals(key)) {
                if (previous == null) {
                    buckets[index] = current.next;
                } else {
                    previous.next = current.next;
                }
                size--;
                return current.getValue();
            }
            previous = current;
            current = current.next;
        }
        return null;
    }

    public MyArrayList<K> keys() {
        MyArrayList<K> result = new MyArrayList<>();
        for (int i = 0; i < capacity; i++) {
            MapEntry<K,V> current = buckets[i];
            while (current != null) {
                result.add(current.getKey());
                current = current.next;
            }
        }
        return result;
    }
    
    private MapEntry<K, V> findEntry(K key) {
        int index = hashValue(key);
        MapEntry<K,V> current = buckets[index];
        while (current != null) {
            if (current.getKey().equals(key))
                return current;
            current = current.next;
        }
        return null;
    }

    public boolean containsKey(K key) {
        return findEntry(key) != null;
    }

    @SuppressWarnings("unchecked")
    private void resize() {
        int newCapacity = capacity * 2;
        MapEntry<K, V>[] newTable = new MapEntry[newCapacity];
        for (int i = 0; i < capacity; i++) {
            MapEntry<K, V> current = buckets[i];
            while (current != null) {
                MapEntry<K, V> next = current.next;
                long h = current.getKey().hashCode();
                long r = Math.floorMod(h * scale + shift, (long) prime);
                int newIndex = (int) (r % newCapacity);
                current.next = newTable[newIndex];
                newTable[newIndex] = current;
                current = next;
            }
        }
        buckets = newTable;
        capacity = newCapacity;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int getCapacity() {
        return capacity;
    }
}
