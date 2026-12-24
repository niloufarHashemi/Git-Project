package mygit.Core;

public class TrackedFile {

    private final String path;
    private final String hash;
    private final String sourceCommitId;

    public TrackedFile(String path, String hash, String sourceCommitId) {
        this.path = path;
        this.hash = hash;
        this.sourceCommitId = sourceCommitId;
    }

    public String getPath() {
        return path;
    }

    public String getHash() {
        return hash;
    }

    public String getSourceCommitId() {
        return sourceCommitId;
    }

    public boolean isPointerIn(String ownerCommitId) {
        return !sourceCommitId.equals(ownerCommitId);
    }
}