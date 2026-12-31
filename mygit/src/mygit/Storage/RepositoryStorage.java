package mygit.Storage;

import mygit.Core.*;
import mygit.DataStructures.BranchNode;
import mygit.DataStructures.MyArrayList;
import mygit.DataStructures.MyStack;

public interface RepositoryStorage {

    boolean exists();
    void create();
    Repository load();
    void saveHead(Head head);
    void saveConfig(Config config);
    void saveStaging(StagingArea staging);
    void writeStagedContent(String path, byte[] content);
    byte[] readStagedContent(String path);
    void deleteStagedContent(String path);
    void clearStaging();
    void saveCommit(Commit commit);
    void writeCommitFile(String commitId, String path, byte[] content);
    byte[] readCommitFile(String commitId, String path);
    void saveBranch(BranchNode<Commit> node, String tipCommitId);
    void saveMergeState(MergeState state);
    void clearMergeState();
    MyArrayList<PullRequest> loadRequests();
    void saveRequest(PullRequest request);
    MyStack<UndoRecord> loadUndoStack();
    void saveUndoStack(MyStack<UndoRecord> stack);
}