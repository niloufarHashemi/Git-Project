package mygit.Algorithms;

import mygit.Core.Commit;
import mygit.DataStructures.BST;
import mygit.DataStructures.MyArrayList;
import mygit.DataStructures.MyHashMap;
import mygit.DataStructures.MyPriorityQueue;
import mygit.Exception.StorageException;

public class CommitGraph {

    public static MyArrayList<Commit> walk(BST<String, Commit> commits, String startId) {
        MyArrayList<Commit> result = new MyArrayList<>();
        MyPriorityQueue<Item> queue = new MyPriorityQueue<>();
        MyHashMap<String, Boolean> seen = new MyHashMap<>();
        push(commits, startId, queue, seen);
        while (!queue.isEmpty()) {
            Commit c = queue.removeMax().getCommit();
            result.add(c);
            push(commits, c.getParentHash(), queue, seen);
            push(commits, c.getSecondParentHash(), queue, seen);
        }
        return result;
    }

    private static void push(BST<String, Commit> commits, String id,
                             MyPriorityQueue<Item> queue, MyHashMap<String, Boolean> seen) {
        if (id == null || seen.containsKey(id))
            return;
        Commit c = commits.get(id);
        if (c == null)
            throw new StorageException("History is broken, missing commit: " + id);
        seen.put(id, true);
        queue.add(new Item(c));
    }
}