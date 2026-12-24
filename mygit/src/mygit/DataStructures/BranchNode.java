package mygit.DataStructures;

public class BranchNode<T extends Identifiable> {
    private final String name;
    private final BranchNode<T> parent;
    private final String forkCommitId;
    private final MyLinkedList<T> commits = new MyLinkedList<>();

    public BranchNode(String name, BranchNode<T> parent, String forkCommitId) {
        this.name = name;
        this.parent = parent;
        this.forkCommitId = forkCommitId;
    }

    public String getName() {
        return name;
    }

    public BranchNode<T> getParent() {
        return parent;
    }

    public String getForkCommitId() {
        return forkCommitId;
    }

    public MyLinkedList<T> getCommits() {
        return commits;
    }
}