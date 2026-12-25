package mygit.ServiceLayer;

import mygit.Algorithms.Hasher;
import mygit.Core.*;
import mygit.DataStructures.*;
import mygit.Exception.InvalidInputException;
import mygit.Storage.*;

public class TrackingService {
    private final RepositoryContext context;
    private final Hasher hasher;

    public TrackingService(RepositoryContext context, Hasher hasher) {
        this.context = context;
        this.hasher = hasher;
    }

    public void add(String rawPath) {
        Repository repo = context.repo();
        WorkspaceStorage ws = context.getWorkspace();
        RepositoryStorage storage = context.getStorage();
        StagingArea staging = repo.getStaging();

        String prefix = ws.cleanPath(rawPath);
        AVLTree<String, TrackedFile> base = context.currentFiles();
        boolean matched = prefix.isEmpty();

        AVLTree<String, Boolean> onDisk = new AVLTree<>();
        MyArrayList<String> working = ws.listFiles(prefix);
        for (int i = 0; i < working.size(); i++) {
            String p = working.get(i);
            onDisk.put(p, true);
            matched = true;
            byte[] content = ws.readBytes(p);
            String hash = hasher.hashBlob(content);
            TrackedFile committed = base.get(p);
            if (committed != null && committed.getHash().equals(hash))
                unstage(staging, storage, p);
            else {
                ChangeType type = committed == null ? ChangeType.ADDED : ChangeType.MODIFIED;
                staging.stage(new StagedEntry(p, type, hash));
                storage.writeStagedContent(p, content);
            }
        }

        MyArrayList<String> tracked = context.trackedHashes().keys();
        for (int i = 0; i < tracked.size(); i++) {
            String p = tracked.get(i);
            if (!isUnder(p, prefix) || onDisk.search(p))
                continue;
            matched = true;
            if (base.search(p)) {
                staging.stage(new StagedEntry(p, ChangeType.DELETED, null));
                storage.deleteStagedContent(p);
            }
            else unstage(staging, storage, p);
        }

        if (!matched)
            throw new InvalidInputException("Path did not match any files: " + rawPath);
        storage.saveStaging(staging);
    }

    public String remove(String rawPath) {
        Repository repo = context.repo();
        WorkspaceStorage ws = context.getWorkspace();
        RepositoryStorage storage = context.getStorage();
        StagingArea staging = repo.getStaging();

        String p = ws.cleanPath(rawPath);
        if (p.isEmpty())
            throw new InvalidInputException("Usage: git rm <file_path>");
        boolean inCommit = context.currentFiles().search(p);
        StagedEntry entry = staging.get(p);
        boolean tracked = entry != null ? entry.getType() != ChangeType.DELETED : inCommit;
        if (!tracked)
            throw new InvalidInputException("File is not tracked: " + p);

        if (inCommit) {
            staging.stage(new StagedEntry(p, ChangeType.DELETED, null));
            storage.deleteStagedContent(p);
        }
        else
            unstage(staging, storage, p);
        if (ws.exists(p))
            ws.deleteFile(p);
        storage.saveStaging(staging);
        return p;
    }

    public String restoreWorking(String rawPath) {
        WorkspaceStorage ws = context.getWorkspace();
        RepositoryStorage storage = context.getStorage();
        StagingArea staging = context.repo().getStaging();
        String p = ws.cleanPath(rawPath);
        if (p.isEmpty())
            throw new InvalidInputException("Usage: git restore [--staged] <file_path>");
        byte[] content;
        StagedEntry entry = staging.get(p);
        if (entry != null) {
            if (entry.getType() == ChangeType.DELETED) {
                throw new InvalidInputException("Deletion of " + p
                        + " is staged. Run \"git restore --staged " + p + "\" first.");
            }
            content = storage.readStagedContent(p);
        } else {
            TrackedFile committed = context.currentFiles().get(p);
            if (committed == null)
                throw new InvalidInputException("File is not tracked: " + p);
            content = storage.readCommitFile(committed.getSourceCommitId(), p);   // may be a pointer
        }
        ws.writeBytes(p, content);
        return p;
    }

    public String restoreStaged(String rawPath) {
        WorkspaceStorage ws = context.getWorkspace();
        RepositoryStorage storage = context.getStorage();
        StagingArea staging = context.repo().getStaging();

        String p = ws.cleanPath(rawPath);
        if (p.isEmpty() || !staging.contains(p))
            throw new InvalidInputException("File is not staged: " + p);
        unstage(staging, storage, p);
        storage.saveStaging(staging);
        return p;
    }

    public String[] listTrackedFiles() {
        return ListUtil.toArray(context.trackedHashes().keys());
    }

    private void unstage(StagingArea staging, RepositoryStorage storage, String path) {
        if (staging.unstage(path))
            storage.deleteStagedContent(path);
    }

    private boolean isUnder(String path, String prefix) {
        return prefix.isEmpty() || path.equals(prefix) || path.startsWith(prefix + "/");
    }
}