package mygit.Core;

import mygit.DataStructures.AVLTree;
import mygit.DataStructures.MyArrayList;

public class StagingArea {

    private final AVLTree<String, StagedEntry> entries = new AVLTree<>();

    public void stage(StagedEntry entry) {
        entries.put(entry.getPath(), entry);
    }

    public boolean unstage(String path) {
        return entries.remove(path);
    }

    public StagedEntry get(String path) {
        return entries.get(path);
    }

    public boolean contains(String path) {
        return entries.search(path);
    }

    public MyArrayList<StagedEntry> entries() {
        return entries.values();
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public int size() {
        return entries.size();
    }

    public void clear() {
        entries.clear();
    }
}