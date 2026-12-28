package mygit.Storage;

public interface StorageProvider {

    String resolve(String base, String path);

    boolean isMissingOrEmpty(String absPath);

    boolean isInside(String base, String path);

    RepositoryStorage repositoryAt(String absPath);

    WorkspaceStorage workspaceAt(String absPath);
}