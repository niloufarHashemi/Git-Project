package mygit.Core;

public class Head {
    private final String branchName;
    private final String commitId;

    private Head(String branchName, String commitId) {
        this.branchName = branchName;
        this.commitId = commitId;
    }

    public static Head onBranch(String branchName) {
        return new Head(branchName, null);
    }

    public static Head detached(String commitId) {
        return new Head(null, commitId);
    }

    public boolean isDetached() {
        return branchName == null;
    }

    public String getBranchName() {
        return branchName;
    }

    public String getCommitId() {
        return commitId;
    }
}