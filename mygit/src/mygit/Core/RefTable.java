package mygit.Core;

import mygit.DataStructures.MyArrayList;
import mygit.DataStructures.MyHashMap;

public class RefTable {

    private final MyHashMap<String, String> refs = new MyHashMap<>();

    public void set(String branch, String commitId) {
        refs.put(branch, commitId);
    }

    public String get(String branch) {
        return refs.get(branch);
    }

    public boolean has(String branch) {
        return refs.containsKey(branch);
    }

    public MyArrayList<String> branchNames() {
        return refs.keys();
    }
}