
package mygit.DataStructures;

public class MyTrie<T> {

    private final TrieNode<T> root;

    public MyTrie() {
        root = new TrieNode<>();
    }

    public void insert(String word, T value) {

        if (word == null || word.trim().isEmpty())
            return;
        String key = word.trim().toLowerCase();
        TrieNode<T> current = root;
        for (int i = 0; i < key.length(); i++) {
            char ch = key.charAt(i);
            TrieNode<T> child = current.getChildren().get(ch);
            if (child == null) {
                child = new TrieNode<>();
                current.getChildren().put(ch, child);
            }
            current = child;
        }
        current.setEndOfWord(true);
        if (!current.getValues().contains(value))
            current.getValues().add(value);
    }

    public MyArrayList<T> searchPrefix(String prefix) {

        MyArrayList<T> result = new MyArrayList<>();
        if (prefix == null || prefix.trim().isEmpty())
            return result;
        String key = prefix.trim().toLowerCase();
        TrieNode<T> current = root;
        for (int i = 0; i < key.length(); i++) {
            char ch = key.charAt(i);
            current = current.getChildren().get(ch);
            if (current == null)
                return result;
        }
        collectValues(current, result);
        return result;
    }

    private void collectValues(TrieNode<T> node, MyArrayList<T> result) {

        for (int i = 0; i < node.getValues().size(); i++) {
            T value = node.getValues().get(i);
            if (!result.contains(value))
                result.add(value);
        }
        MyArrayList<Character> keys = node.getChildren().keys();
        for (int i = 0; i < keys.size(); i++) {
            TrieNode<T> child = node.getChildren().get(keys.get(i));
            collectValues(child, result);
        }
    }

    public boolean containsWord(String word) {
        if (word == null || word.trim().isEmpty())
            return false;
        String key = word.trim().toLowerCase();
        TrieNode<T> current = root;
        for (int i = 0; i < key.length(); i++) {
            current = current.getChildren().get(key.charAt(i));
            if (current == null)
                return false;
        }
        return current.isEndOfWord();
    }

    public boolean startsWith(String prefix) {
        if (prefix == null || prefix.trim().isEmpty())
            return false;
        String key = prefix.trim().toLowerCase();
        TrieNode<T> current = root;
        for (int i = 0; i < key.length(); i++) {
            current = current.getChildren().get(key.charAt(i));
            if (current == null)
                return false;
        }
        return true;
    }
}
