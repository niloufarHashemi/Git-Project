package mygit.ServiceLayer;

import mygit.Algorithms.Hasher;
import mygit.Core.*;
import mygit.DataStructures.*;
import mygit.Exception.*;
import mygit.Storage.RepositoryStorage;

public class CommitService {
    private final RepositoryContext context;
    private final Hasher hasher;
    private final PrefixSearchService prefixSearchService;

    public CommitService(RepositoryContext context, Hasher hasher, PrefixSearchService prefixSearchService) {
        this.context = context;
        this.hasher = hasher;
        this.prefixSearchService = prefixSearchService;
    }

    private String create(String message, boolean allowEmpty, String secondParentId) {
        Repository repo = context.repo();
        RepositoryStorage storage = context.getStorage();
        StagingArea staging = repo.getStaging();
        Config config = repo.getConfig();
        Head head = repo.getHead();
        String text = message == null ? "" : message.trim();
        if (text.isEmpty())
            throw new InvalidInputException("Commit message must not be empty.");
        if (!allowEmpty && staging.isEmpty())
            throw new StateException("Nothing to commit: the staging area is empty.");
        if (!config.hasUser())
            throw new StateException("Author is not set. Run: git register <name> <email>");
        if (head.isDetached())
            throw new StateException("Cannot commit in detached HEAD state. Create a branch first.");
        BranchNode<Commit> node = repo.getBranches().get(head.getBranchName());
        if (node == null)
            throw new StorageException("Current branch is missing: " + head.getBranchName());

        Commit parent = context.currentCommit();
        String parentId = parent == null ? null : parent.getId();
        AVLTree<String, String> snapshot = context.trackedHashes();
        MyArrayList<String> paths = snapshot.keys();

        long timestamp = System.currentTimeMillis();
        String id = hasher.hashCommit(buildMetadata(parentId, secondParentId, paths, snapshot, config, timestamp, text));
        while (repo.getCommits().search(id)) {
            timestamp++;
            id = hasher.hashCommit(buildMetadata(parentId, secondParentId, paths, snapshot, config, timestamp, text));
        }

        AVLTree<String, TrackedFile> base = context.currentFiles();
        AVLTree<String, TrackedFile> tree = new AVLTree<>();
        for (int i = 0; i < paths.size(); i++) {
            String path = paths.get(i);
            StagedEntry entry = staging.get(path);
            if (entry != null && entry.getType() != ChangeType.DELETED) {
                storage.writeCommitFile(id, path, storage.readStagedContent(path));
                tree.put(path, new TrackedFile(path, entry.getHash(), id));
            } else {
                tree.put(path, base.get(path));
            }
        }

        Commit commit = new Commit(id, parentId, secondParentId, config.getUserName(), config.getUserEmail(), timestamp,
                            text, tree);

        storage.saveCommit(commit);
        repo.getCommits().put(id, commit);
        node.getCommits().addLast(commit);
        repo.getRefs().set(node.getName(), id);
        storage.saveBranch(node, id);
        repo.getUndoStack().push(new UndoRecord(node.getName(), parentId));
        storage.saveUndoStack(repo.getUndoStack());
        prefixSearchService.indexCommit(commit);
        staging.clear();
        storage.clearStaging();
        return "[" + node.getName() + " " + id.substring(0, 7) + "] " + text;
    }

    public void requireCanCommit() {
        context.requireNoMerge();
        Repository repo = context.repo();
        if (repo.getStaging().isEmpty())
            throw new StateException("Nothing to commit: the staging area is empty.");
        if (!repo.getConfig().hasUser())
            throw new StateException("Author is not set. Run: git register <name> <email>");
        if (repo.getHead().isDetached())
            throw new StateException("Cannot commit in detached HEAD state. Create a branch first.");
    }

    public String commit(String message) {
        context.requireNoMerge();
        return create(message, false, null);
    }

    // used by revert: one parent, may be empty
    public String commitMerge(String message) {
        return create(message, true, null);
    }

    public String commitMerge(String message, String secondParentId) {
        return create(message, true, secondParentId);
    }

    private static String buildMetadata(String parentId, String secondParentId, MyArrayList<String> paths,
                                        AVLTree<String, String> snapshot, Config config,
                                        long timestamp, String message) {
        StringBuilder sb = new StringBuilder();
        sb.append("parent=").append(parentId == null ? "" : parentId).append('\n');
        if (secondParentId != null)
            sb.append("parent2=").append(secondParentId).append('\n');
        for (int i = 0; i < paths.size(); i++) {
            sb.append("file=").append(paths.get(i)).append('\t')
                    .append(snapshot.get(paths.get(i))).append('\n');
        }
        sb.append("author=").append(config.getUserName())
                .append(" <").append(config.getUserEmail()).append(">\n");
        sb.append("timestamp=").append(timestamp).append('\n');
        sb.append("message=").append(message);
        return sb.toString();
    }
}