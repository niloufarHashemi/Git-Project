package mygit.Storage;

import java.io.File;

public class FileStorageProvider implements StorageProvider {

    @Override
    public String resolve(String base, String path) {
        File f = new File(path);
        if (!f.isAbsolute())
            f = new File(base, path);
        return f.toPath().toAbsolutePath().normalize().toString();
    }

    @Override
    public boolean isMissingOrEmpty(String absPath) {
        File f = new File(absPath);
        if (!f.exists())
            return true;
        if (!f.isDirectory())
            return false;
        String[] names = f.list();
        return names == null || names.length == 0;
    }

    @Override
    public boolean isInside(String base, String path) {
        String b = new File(base).toPath().toAbsolutePath().normalize().toString();
        String p = new File(path).toPath().toAbsolutePath().normalize().toString();
        return p.equals(b) || p.startsWith(b + File.separator);
    }

    @Override
    public RepositoryStorage repositoryAt(String absPath) {
        return new FileRepositoryStorage(new FileManager(absPath));
    }

    @Override
    public WorkspaceStorage workspaceAt(String absPath) {
        return new FileManager(absPath);
    }
}