package mygit.ServiceLayer;

import mygit.Algorithms.Hasher;
import mygit.Core.*;
import mygit.DataStructures.*;
import mygit.Exception.StateException;

public class StatusService {
    private final RepositoryContext context;
    private final Hasher hasher;

    public StatusService(RepositoryContext context, Hasher hasher) {
        this.context = context;
        this.hasher = hasher;
    }

    public StatusReport status() {
        Repository repo = context.repo();

        MyArrayList<String> staged = new MyArrayList<>();
        MyArrayList<StagedEntry> entries = repo.getStaging().entries();
        for (int i = 0; i < entries.size(); i++) {
            StagedEntry e = entries.get(i);
            String label;
            switch (e.getType()) {
                case ADDED:
                    label = "new: ";
                    break;
                case MODIFIED:
                    label = "modified: ";
                    break;
                default:
                    label = "deleted: ";
                    break;
            }
            staged.add(label + e.getPath());
        }

        AVLTree<String, String> reference = context.trackedHashes();
        AVLTree<String, Boolean> onDisk = new AVLTree<>();
        MyArrayList<String> listed = context.getWorkspace().listFiles("");
        for (int i = 0; i < listed.size(); i++)
            onDisk.put(listed.get(i), true);
        MyArrayList<String> modified = new MyArrayList<>();
        MyArrayList<String> untracked = new MyArrayList<>();
        MyArrayList<String> working = onDisk.keys();
        for (int i = 0; i < working.size(); i++) {
            String p = working.get(i);
            String refHash = reference.get(p);
            if (refHash == null)
                untracked.add(p);
            else {
                String now = hasher.hashBlob(context.getWorkspace().readBytes(p));
                if (!now.equals(refHash))
                    modified.add(p);
            }
        }

        MyArrayList<String> deleted = new MyArrayList<>();
        MyArrayList<String> refPaths = reference.keys();
        for (int i = 0; i < refPaths.size(); i++) {
            if (!onDisk.search(refPaths.get(i))) {
                deleted.add(refPaths.get(i));
            }
        }
        MergeState merge = repo.getMergeState();
        String mergeLine = merge == null ? null
                : "Merging branch '" + merge.getSourceBranch() + "' ("
                + merge.getConflicts().size() + " conflict(s) unresolved)";

        return new StatusReport(branchLine(repo.getHead()), mergeLine,
                ListUtil.toArray(staged), ListUtil.toArray(modified),
                ListUtil.toArray(deleted), ListUtil.toArray(untracked));
    }

    public void requireClean() {
        requireClean("switch");
    }

    public void requireClean(String action) {
        StatusReport r = status();
        if (!r.isClean()) {
            throw new StateException("Cannot " + action + ": you have uncommitted changes ("
                    + r.staged.length + " staged, " + r.modified.length + " modified, "
                    + r.deleted.length + " deleted, " + r.untracked.length + " untracked). "
                    + "Commit or discard them first.");
        }
    }

    private static String branchLine(Head head) {
        if (head.isDetached()) {
            String id = head.getCommitId();
            return "HEAD detached at " + (id.length() > 7 ? id.substring(0, 7) : id);
        }
        return "On branch " + head.getBranchName();
    }
}