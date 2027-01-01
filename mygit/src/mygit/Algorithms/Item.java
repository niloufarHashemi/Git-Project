package mygit.Algorithms;

import mygit.Core.Commit;

public class Item implements Comparable<Item> {
    private final Commit commit;

    public Item(Commit commit) {
        this.commit = commit;
    }

    @Override
    public int compareTo(Item o) {
        int byTime = Long.compare(commit.getTimestamp(), o.commit.getTimestamp());
        return byTime != 0 ? byTime : commit.getId().compareTo(o.commit.getId());
    }

    public Commit getCommit() {
        return commit;
    }
}
