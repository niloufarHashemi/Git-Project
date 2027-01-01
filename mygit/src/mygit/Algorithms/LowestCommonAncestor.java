package mygit.Algorithms;

import mygit.Core.Commit;
import mygit.DataStructures.BST;
import mygit.DataStructures.MyArrayList;
import mygit.DataStructures.MyHashMap;
import mygit.Exception.InvalidInputException;
import mygit.Exception.StorageException;

public class LowestCommonAncestor {
    private final BST<String, Commit> commits;

    public LowestCommonAncestor(BST<String, Commit> commits) {
        this.commits = commits;
    }

    public String find(String targetTip, String sourceTip) {
        if (targetTip == null || sourceTip == null)
            throw new InvalidInputException("Both commits are needed to find the common ancestor.");
        MyHashMap<String, Boolean> target = new MyHashMap<>();
        MyArrayList<Commit> list = CommitGraph.walk(commits, targetTip);
        for (int i = 0; i < list.size(); i++)
            target.put(list.get(i).getId(), true);
        list = CommitGraph.walk(commits, sourceTip);
        for (int i = 0; i < list.size(); i++) {
            if (target.containsKey(list.get(i).getId()))
                return list.get(i).getId();
        }
        return null;
    }
}