package mygit.Core;

import mygit.DataStructures.MyArrayList;

public class MergeState {

    private final String sourceBranch;
    private final String baseCommitId;
    private final String sourceCommitId;
    private final MyArrayList<String> conflicts;

    public MergeState(String sourceBranch, String baseCommitId, String sourceCommitId,
                      MyArrayList<String> conflicts) {
        this.sourceBranch = sourceBranch;
        this.baseCommitId = baseCommitId;
        this.sourceCommitId = sourceCommitId;
        this.conflicts = conflicts;
    }

    public String getSourceBranch() { return sourceBranch; }
    public String getBaseCommitId() { return baseCommitId; }
    public String getSourceCommitId() { return sourceCommitId; }
    public MyArrayList<String> getConflicts() { return conflicts; }

    public boolean hasConflict(String path) {
        return conflicts.contains(path);
    }

    public void removeConflict(String path) {
        int index = conflicts.indexOf(path);
        if (index >= 0) {
            conflicts.removeAt(index);
        }
    }

    public boolean isResolved() {
        return conflicts.isEmpty();
    }
}