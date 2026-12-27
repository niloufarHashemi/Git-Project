package mygit.ServiceLayer;

import mygit.Core.Commit;
import mygit.Core.Head;
import mygit.Core.Repository;
import mygit.Core.TrackedFile;
import mygit.DataStructures.AVLTree;
import mygit.DataStructures.MyArrayList;
import mygit.Exception.StateException;
import mygit.Exception.StorageException;
import mygit.Exception.VcsException;

public class RevertService {

    private final RepositoryContext context;
    private final StatusService statusService;
    private final CommitService commitService;
    private final ChangeApplier applier;

    public RevertService(RepositoryContext context, StatusService statusService,
                         CommitService commitService) {
        this.context = context;
        this.statusService = statusService;
        this.commitService = commitService;
        this.applier = new ChangeApplier(context);
    }

    public String revert(String idOrPrefix) {
        Repository repo = context.repo();
        if (repo.getCommits().isEmpty())
            throw new StateException("No commits yet. Nothing to revert.");
        context.requireNoMerge();
        Head head = repo.getHead();
        if (head.isDetached())
            throw new StateException("Cannot revert in detached HEAD state. Checkout a branch first.");
        statusService.requireClean("revert");

        Commit target = context.resolveCommit(idOrPrefix);
        Commit tip = context.currentCommit();
        if (!isInHistory(repo, target.getId(), tip.getId()))
            throw new StateException("Commit " + shortId(target.getId())
                    + " is not in the history of branch '" + head.getBranchName() + "'.");

        AVLTree<String, TrackedFile> after = target.getFiles();
        AVLTree<String, TrackedFile> before = new AVLTree<>();
        if (target.hasParent()) {
            Commit parent = repo.getCommits().get(target.getParentHash());
            if (parent == null)
                throw new StorageException("Parent commit is missing: " + target.getParentHash());
            before = parent.getFiles();
        }
        AVLTree<String, TrackedFile> now = tip.getFiles();
        MyArrayList<String> paths = new MyArrayList<>();
        MyArrayList<TrackedFile> wanted = new MyArrayList<>();
        MyArrayList<String> afterPaths = after.keys();
        for (int i = 0; i < afterPaths.size(); i++) {
            String p = afterPaths.get(i);
            TrackedFile b = before.get(p);
            if (b == null || !b.getHash().equals(after.get(p).getHash())) {
                paths.add(p);
                wanted.add(b);
            }
        }
        MyArrayList<String> beforePaths = before.keys();
        for (int i = 0; i < beforePaths.size(); i++) {
            String p = beforePaths.get(i);
            if (!after.search(p)) {
                paths.add(p);
                wanted.add(before.get(p));
            }
        }
        if (paths.isEmpty())
            throw new StateException("Commit " + shortId(target.getId())
                    + " changed no files. Nothing to revert.");

        MyArrayList<String> blocked = new MyArrayList<>();
        for (int i = 0; i < paths.size(); i++) {
            String p = paths.get(i);
            TrackedFile atCommit = after.get(p);
            TrackedFile atHead = now.get(p);
            boolean same = atCommit == null ? atHead == null
                    : atHead != null && atHead.getHash().equals(atCommit.getHash());
            if (!same)
                blocked.add(p);
        }
        if (!blocked.isEmpty()) {
            StringBuilder sb = new StringBuilder("Cannot revert " + shortId(target.getId())
                    + ": these files were changed again by later commits:");
            for (int i = 0; i < blocked.size(); i++)
                sb.append("\n  ").append(blocked.get(i));
            throw new StateException(sb.toString());
        }

        MyArrayList<byte[]> data = new MyArrayList<>();
        for (int i = 0; i < paths.size(); i++) {
            TrackedFile w = wanted.get(i);
            data.add(w == null ? null
                    : context.getStorage().readCommitFile(w.getSourceCommitId(), w.getPath()));
        }

        try {
            for (int i = 0; i < paths.size(); i++) {
                TrackedFile w = wanted.get(i);
                applier.apply(paths.get(i), w == null ? null : w.getHash(), data.get(i));
            }
            context.getStorage().saveStaging(repo.getStaging());
        } catch (VcsException e) {
            context.reload();
            throw e;
        }
        return commitService.commitMerge("Revert \"" + target.getMessage() + "\"");
    }

    private static boolean isInHistory(Repository repo, String targetId, String tipId) {
        String current = tipId;
        while (current != null) {
            if (current.equals(targetId))
                return true;
            Commit c = repo.getCommits().get(current);
            if (c == null)
                throw new StorageException("History is broken, missing commit: " + current);
            current = c.getParentHash();
        }
        return false;
    }

    private static String shortId(String id) {
        return id.length() > 7 ? id.substring(0, 7) : id;
    }
}