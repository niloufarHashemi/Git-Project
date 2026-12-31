package mygit.Core;

import mygit.Exception.InvalidInputException;

public class UndoRecord {

    private final String branchName;
    private final String commitId;

    public UndoRecord(String branchName, String commitId) {
        if (branchName == null || branchName.isEmpty())
            throw new InvalidInputException("Branch name is required.");
        this.branchName = branchName;
        this.commitId = commitId;
    }

    public String getBranchName() {
        return branchName;
    }

    public String getCommitId() {
        return commitId;
    }
}
