package mygit.Core;

import mygit.DataStructures.BST;
import mygit.DataStructures.BranchTree;
import mygit.DataStructures.MyStack;

public class Repository {
    private final BST<String, Commit> commits;
    private final BranchTree<Commit> branches;
    private final RefTable refs;
    private final StagingArea staging;
    private final Config config;
    private Head head;
    private MergeState mergeState;
    private final MyStack<UndoRecord> undoStack;

    public Repository(BST<String, Commit> commits, BranchTree<Commit> branches, RefTable refs,
                      Head head, Config config, StagingArea staging, MyStack<UndoRecord> undoStack) {

        this.commits = commits;
        this.branches = branches;
        this.refs = refs;
        this.head = head;
        this.config = config;
        this.staging = staging;
        this.undoStack = undoStack;
    }

    public MergeState getMergeState() { return mergeState; }
    public void setMergeState(MergeState mergeState) {
        this.mergeState = mergeState;
    }
    public BST<String, Commit> getCommits() { return commits; }
    public BranchTree<Commit> getBranches() { return branches; }
    public RefTable getRefs() { return refs; }
    public StagingArea getStaging() { return staging; }
    public Config getConfig() { return config; }
    public Head getHead() { return head; }
    public void setHead(Head head) {
        this.head = head;
    }
    public MyStack<UndoRecord> getUndoStack() {
        return undoStack;
    }
}