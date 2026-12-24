package mygit.Algorithms;

public interface Hasher {
    String hashBlob(byte[] content);
    String hashCommit(String metadata);
}