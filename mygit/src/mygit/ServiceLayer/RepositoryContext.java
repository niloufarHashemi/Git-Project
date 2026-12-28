package mygit.ServiceLayer;

import mygit.Algorithms.LowestCommonAncestor;
import mygit.Core.*;
import mygit.DataStructures.AVLTree;
import mygit.DataStructures.MyArrayList;
import mygit.Exception.InvalidInputException;
import mygit.Exception.RepositoryException;
import mygit.Exception.StateException;
import mygit.Exception.StorageException;
import mygit.Storage.*;

public class RepositoryContext {

    private RepositoryStorage storage;
    private WorkspaceStorage workspace;
    private String rootPath;
    private Repository repository;

    public RepositoryContext(RepositoryStorage storage, WorkspaceStorage workspace, String rootPath) {
        this.storage = storage;
        this.workspace = workspace;
        this.rootPath = rootPath;
    }

    public Repository repo() {
        if (repository == null) {
            if (!storage.exists())
                throw new RepositoryException("Not a mygit repository. Run \"git init\" first.");
            repository = storage.load();
        }
        return repository;
    }

    public void reload() {
        repository = storage.load();
    }

    public Commit currentCommit() {
        Repository r = repo();
        Head h = r.getHead();
        String id = h.isDetached() ? h.getCommitId() : r.getRefs().get(h.getBranchName());
        if (id == null)
            return null;
        Commit c = r.getCommits().get(id);
        if (c == null)
            throw new StorageException("HEAD points to a missing commit: " + id);
        return c;
    }

    public AVLTree<String, TrackedFile> currentFiles() {
        Commit c = currentCommit();
        return c == null ? new AVLTree<String, TrackedFile>() : c.getFiles();
    }

    public AVLTree<String, String> trackedHashes() {
        AVLTree<String, String> result = new AVLTree<>();
        MyArrayList<TrackedFile> committed = currentFiles().values();
        for (int i = 0; i < committed.size(); i++)
            result.put(committed.get(i).getPath(), committed.get(i).getHash());
        MyArrayList<StagedEntry> staged = repo().getStaging().entries();
        for (int i = 0; i < staged.size(); i++) {
            StagedEntry e = staged.get(i);
            if (e.getType() == ChangeType.DELETED)
                result.remove(e.getPath());
            else
                result.put(e.getPath(), e.getHash());
        }
        return result;
    }

    public Commit resolveCommit(String idOrPrefix) {
        Repository r = repo();
        if (r.getCommits().isEmpty())
            throw new StateException("No commits yet.");
        String key = idOrPrefix == null ? "" : idOrPrefix.trim().toLowerCase();
        if (key.isEmpty())
            throw new InvalidInputException("Commit id must not be empty.");
        Commit exact = r.getCommits().get(key);
        if (exact != null)
            return exact;
        if (key.length() < 4)
            throw new InvalidInputException("Invalid commit id: " + idOrPrefix);
        Commit found = null;
        MyArrayList<String> ids = r.getCommits().keys();
        for (int i = 0; i < ids.size(); i++) {
            if (ids.get(i).startsWith(key)) {
                if (found != null)
                    throw new InvalidInputException("Ambiguous commit id: " + idOrPrefix);
                found = r.getCommits().get(ids.get(i));
            }
        }
        if (found == null)
            throw new InvalidInputException("Commit not found: " + idOrPrefix);
        return found;
    }

    public String commonAncestor(String idA, String idB) {
        Repository r = repo();
        return new LowestCommonAncestor(id -> {
            Commit c = r.getCommits().get(id);
            if (c == null)
                throw new StorageException("History is broken, missing commit: " + id);
            return c.getParentHash();
        }).find(idA, idB);
    }

    public void requireNoMerge() {
        if (repo().getMergeState() != null) {
            throw new StateException(
                    "A merge is in progress. Resolve all conflicts or run: git merge --abort");
        }
    }

    public void rebind(RepositoryStorage newStorage, WorkspaceStorage newWorkspace, String newRootPath) {
        this.storage = newStorage;
        this.workspace = newWorkspace;
        this.rootPath = newRootPath;
        this.repository = null;
    }

    public String getRootPath() {
        return rootPath;
    }

    public RepositoryStorage getStorage() {
        return storage;
    }

    public WorkspaceStorage getWorkspace() {
        return workspace;
    }
}