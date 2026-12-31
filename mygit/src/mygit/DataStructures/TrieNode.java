package mygit.DataStructures;

public class TrieNode<T> {
    private final MyHashMap<Character, TrieNode<T>> children;
    private final MyArrayList<T> values;
    private boolean isEndOfWord;

    public TrieNode() {
        children = new MyHashMap<>();
        values = new MyArrayList<>();
        isEndOfWord = false;
    }

    public MyHashMap<Character, TrieNode<T>> getChildren() {
        return children;
    }
    public MyArrayList<T> getValues() {
        return values;
    }
    public boolean isEndOfWord() {
        return isEndOfWord;
    }
    public void setEndOfWord(boolean endOfWord) {
        isEndOfWord = endOfWord;
    }
}
