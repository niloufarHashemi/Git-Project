package mygit.Storage;

import mygit.DataStructures.MyArrayList;
import mygit.Exception.InvalidInputException;
import mygit.Exception.StorageException;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

public class FileManager implements WorkspaceStorage {
    public static final String REPO_DIR = ".mygit";
    private final File root;

    public FileManager(String rootPath) {
        this.root = new File(rootPath).toPath().toAbsolutePath().normalize().toFile();
    }

    public static String normalize(String relPath) {
        String p = relPath.replace('\\', '/');
        boolean absolute = p.startsWith("/") || (p.length() > 1 && p.charAt(1) == ':');
        if (absolute)
            throw new InvalidInputException("Absolute paths are not allowed: " + relPath);

        StringBuilder sb = new StringBuilder();
        int start = 0;
        while (start <= p.length()) {
            int end = p.indexOf('/', start);
            if (end < 0)
                end = p.length();

            String part = p.substring(start, end);
            if (part.equals(".."))
                throw new InvalidInputException("Path escapes the project: " + relPath);

            if (!part.isEmpty() && !part.equals(".")) {
                if (!sb.isEmpty()) {
                    sb.append('/');
                }
                sb.append(part);
            }
            start = end + 1;
        }
        return sb.toString();
    }

    private File resolve(String relPath) {
        String clean = normalize(relPath);
        return clean.isEmpty() ? root : new File(root, clean);
    }

    public boolean exists(String relPath) {
        return resolve(relPath).exists();
    }

    public boolean isFile(String relPath) {
        return resolve(relPath).isFile();
    }

    public boolean isDirectory(String relPath) {
        String clean = cleanPath(relPath);
        File file = resolve(clean);
        return file.exists() && file.isDirectory();
    }

    public byte[] readBytes(String relPath) {
        File f = resolve(relPath);
        if (!f.isFile())
            throw new StorageException("File not found: " + relPath);
        try {
            return Files.readAllBytes(f.toPath());
        }
        catch (IOException e) {
            throw new StorageException("Cannot read file: " + relPath, e);
        }
    }

    public void writeBytes(String relPath, byte[] data) {
        File f = resolve(relPath);
        try {
            File parent = f.getParentFile();
            if (parent != null) {
                Files.createDirectories(parent.toPath());
            }
            Files.write(f.toPath(), data);
        }
        catch (IOException e) {
            throw new StorageException("Cannot write file: " + relPath, e);
        }
    }

    @Override
    public String cleanPath(String relPath) {
        String clean = normalize(relPath);
        String lower = clean.toLowerCase();
        if (lower.equals(REPO_DIR) || lower.startsWith(REPO_DIR + "/"))
            throw new InvalidInputException("The repository folder " + REPO_DIR
                    + " cannot be used as a project path: " + relPath);
        return clean;
    }

    public void makeDirectory(String relPath) {
        try {
            Files.createDirectories(resolve(relPath).toPath());
        }
        catch (IOException e) {
            throw new StorageException("Cannot create folder: " + relPath, e);
        }
    }

    public void deleteFile(String relPath) {
        File f = resolve(relPath);
        try {
            Files.deleteIfExists(f.toPath());
        }
        catch (IOException e) {
            throw new StorageException("Cannot delete file: " + relPath, e);
        }
        File parent = f.getParentFile();
        while (parent != null && !parent.equals(root)) {
            String[] children = parent.list();
            if (children == null || children.length > 0) return;
            if (!parent.delete()) return;
            parent = parent.getParentFile();
        }
    }

    public void deleteTree(String relPath) {
        File f = resolve(relPath);
        if (!f.exists()) return;
        deleteRecursively(f);
    }

    public MyArrayList<String> listChildren(String relDir) {
        MyArrayList<String> result = new MyArrayList<>();
        String[] names = resolve(relDir).list();
        if (names == null) return result;
        for (String x : names)
            result.add(x);
        return result;
    }

    public MyArrayList<String> listFiles(String relDir) {
        MyArrayList<String> result = new MyArrayList<>();
        String base = normalize(relDir);
        File dir = base.isEmpty() ? root : new File(root, base);
        if (dir.isFile()) {
            result.add(base);
            return result;
        }
        walk(dir, base, result);
        return result;
    }

    private void walk(File dir, String relPrefix, MyArrayList<String> out) {
        File[] children = dir.listFiles();
        if (children == null) return;

        for (File x : children) {
            String name = x.getName();
            if (relPrefix.isEmpty() && name.equals(REPO_DIR)) continue;
            String rel = relPrefix.isEmpty() ? name : relPrefix + "/" + name;
            if (x.isDirectory())
                walk(x, rel, out);
            else
                out.add(rel);
        }
    }

    private void deleteRecursively(File f) {
        File[] children = f.listFiles();
        if (children != null) {
            for (File x : children)
                deleteRecursively(x);
        }
        if (!f.delete())
            throw new StorageException("Cannot delete: " + f.getPath());
    }

    public File getRoot() {
        return root;
    }
}