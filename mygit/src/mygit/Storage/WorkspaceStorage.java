package mygit.Storage;

import mygit.DataStructures.MyArrayList;

public interface WorkspaceStorage {

    boolean exists(String relPath);

    boolean isFile(String relPath);

    byte[] readBytes(String relPath);

    void writeBytes(String relPath, byte[] data);

    void deleteFile(String relPath);

    MyArrayList<String> listFiles(String relDir);

    String cleanPath(String relPath);
}