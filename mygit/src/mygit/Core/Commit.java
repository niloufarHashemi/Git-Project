package mygit.Core;

import mygit.DataStructures.AVLTree;
import mygit.DataStructures.Identifiable;

public class Commit implements Identifiable {

    private final String id;
    private final String parentHash;
    private final String secondParentHash;
    private final String authorName;
    private final String authorEmail;
    private final long timestamp;
    private final String message;
    private final AVLTree<String, TrackedFile> files;

    public Commit(String id, String parentHash, String secondParentHash, String authorName, String authorEmail,
                  long timestamp, String message, AVLTree<String, TrackedFile> files) {
        this.id = id;
        this.parentHash = parentHash;
        this.secondParentHash = secondParentHash;
        this.authorName = authorName;
        this.authorEmail = authorEmail;
        this.timestamp = timestamp;
        this.message = message;
        this.files = files;
    }

    public String getId() {
        return id;
    }

    public String getParentHash() {
        return parentHash;
    }

    public boolean hasParent() {
        return parentHash != null;
    }

    public String getAuthorName() {
        return authorName;
    }

    public String getAuthorEmail() {
        return authorEmail;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getMessage() {
        return message;
    }

    public AVLTree<String, TrackedFile> getFiles() {
        return files;
    }

    public String getSecondParentHash() {
        return secondParentHash;
    }
}