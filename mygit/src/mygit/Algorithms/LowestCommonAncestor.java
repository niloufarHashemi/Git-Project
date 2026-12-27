package mygit.Algorithms;

import mygit.DataStructures.MyHashMap;
import mygit.Exception.InvalidInputException;
import mygit.Exception.StorageException;

public class LowestCommonAncestor {

    private final ParentLookup lookup;

    public LowestCommonAncestor(ParentLookup lookup) {
        this.lookup = lookup;
    }

    public String find(String targetTip, String sourceTip) {
        if (targetTip == null || sourceTip == null)
            throw new InvalidInputException("Both commits are needed to find the common ancestor.");
        MyHashMap<String, Boolean> targetPath = new MyHashMap<>();
        String current = targetTip;
        while (current != null) {
            if (targetPath.containsKey(current))
                throw new StorageException("Commit history has a cycle at " + current);
            targetPath.put(current, true);
            current = lookup.parentOf(current);
        }

        MyHashMap<String, Boolean> sourcePath = new MyHashMap<>();
        current = sourceTip;
        while (current != null) {
            if (targetPath.containsKey(current))
                return current;
            if (sourcePath.containsKey(current))
                throw new StorageException("Commit history has a cycle at " + current);
            sourcePath.put(current, true);
            current = lookup.parentOf(current);
        }
        return null;
    }
}