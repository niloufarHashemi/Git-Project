package mygit.Storage;

import mygit.Core.Commit;
import mygit.Core.Config;
import mygit.Core.Head;
import mygit.Core.Repository;
import mygit.Core.StagingArea;
import mygit.DataStructures.BranchNode;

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
}