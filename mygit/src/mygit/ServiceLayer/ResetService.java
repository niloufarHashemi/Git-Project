package mygit.ServiceLayer;

import mygit.Core.*;
import mygit.DataStructures.*;
import mygit.Exception.*;
import mygit.Storage.RepositoryStorage;

public class ResetService {

    private final RepositoryContext context;

    public ResetService(RepositoryContext context) {
        this.context = context;
    }

    public String reset(String commitId, String mode, boolean confirmed) {

        Repository repo = context.repo();
        context.requireNoMerge();
        Head head = repo.getHead();
        if (head.isDetached())
            throw new StateException("Cannot reset while HEAD is detached.");
        String branchName = head.getBranchName();
        String currentId = repo.getRefs().get(branchName);
        if (currentId == null)
            throw new StateException("Current branch has no commits.");
        Commit current = repo.getCommits().get(currentId);
        Commit target = context.resolveCommit(commitId);
        if (!isInBranchHistory(repo.getBranches().get(branchName), target.getId()))
            throw new InvalidInputException("Target commit is not in the current branch history.");
        if (!isAncestor(currentId, target.getId()))
            throw new InvalidInputException("Target commit must be an ancestor of HEAD.");
        String selectedMode = mode == null ? "mixed" : mode;

        if (!selectedMode.equals("soft") && !selectedMode.equals("mixed") && !selectedMode.equals("hard"))
            throw new InvalidInputException("Reset mode must be soft, mixed or hard.");
        if (selectedMode.equals("hard") && !confirmed)
            throw new StateException("Hard reset requires user confirmation.");
        if (currentId.equals(target.getId()))
            return "Already at the requested commit.";
        repo.getUndoStack().push(new UndoRecord(branchName, currentId));
        context.getStorage().saveUndoStack(repo.getUndoStack());
        applyReset(target, selectedMode);
        return "Reset branch '" + branchName + "' to " + target.getId().substring(0, 7)
                + " (" + selectedMode + ").";
    }

    private void applyReset(Commit target, String mode) {

        Repository repo = context.repo();
        RepositoryStorage storage = context.getStorage();
        Head head = repo.getHead();
        String branchName = head.getBranchName();
        String currentId = repo.getRefs().get(branchName);
        Commit current = repo.getCommits().get(currentId);
        switch (mode) {
            case "soft" -> stageDifferences(current, target);
            case "mixed" -> {
                repo.getStaging().clear();
                storage.clearStaging();
            }
            case "hard" -> {
                new FileSwitcher(context).switchFiles(current.getFiles(), target.getFiles());
                repo.getStaging().clear();
                storage.clearStaging();
            }
        }
        BranchNode<Commit> node = repo.getBranches().get(branchName);

        rebuildBranchCommits(node, target);
        repo.getRefs().set(branchName, target.getId());
        storage.saveBranch(node, target.getId());
    }

    private void stageDifferences(Commit oldCommit, Commit target) {

        Repository repo = context.repo();
        RepositoryStorage storage = context.getStorage();
        StagingArea staging = repo.getStaging();
        staging.clear();
        storage.clearStaging();
        AVLTree<String, TrackedFile> oldFiles = oldCommit.getFiles();
        AVLTree<String, TrackedFile> targetFiles = target.getFiles();
        MyArrayList<String> oldPaths = oldFiles.keys();
        for (int i = 0; i < oldPaths.size(); i++) {
            String path = oldPaths.get(i);
            TrackedFile oldFile = oldFiles.get(path);
            TrackedFile targetFile = targetFiles.get(path);
            if (targetFile == null) {
                byte[] content = storage.readCommitFile(oldFile.getSourceCommitId(), path);
                storage.writeStagedContent(path, content);
                staging.stage(new StagedEntry(path, ChangeType.ADDED, oldFile.getHash()));
            }
            else if (!oldFile.getHash().equals(targetFile.getHash())) {
                byte[] content = storage.readCommitFile(oldFile.getSourceCommitId(), path);
                storage.writeStagedContent(path, content);
                staging.stage(new StagedEntry(path, ChangeType.MODIFIED, oldFile.getHash()));
            }
        }
        MyArrayList<String> targetPaths = targetFiles.keys();
        for (int i = 0; i < targetPaths.size(); i++) {
            String path = targetPaths.get(i);
            if (!oldFiles.search(path))
                staging.stage(new StagedEntry(path, ChangeType.DELETED, null));
        }
        storage.saveStaging(staging);
    }

    private boolean isAncestor(String currentId, String targetId) {

        Repository repo = context.repo();
        String id = currentId;
        while (id != null) {
            if (id.equals(targetId))
                return true;
            Commit commit = repo.getCommits().get(id);
            if (commit == null)
                return false;
            id = commit.getParentHash();
        }
        return false;
    }

    private boolean isInBranchHistory(BranchNode<Commit> node, String targetId) {

        if (node == null)
            return false;
        if (targetId.equals(node.getForkCommitId()))
            return true;
        MyLinkedList<Commit> commits = node.getCommits();
        for (int i = 0; i < commits.size(); i++) {
            if (commits.get(i).getId().equals(targetId))
                return true;
        }
        return false;
    }

    public String undo(boolean confirmed) {

        Repository repo = context.repo();
        context.requireNoMerge();
        Head head = repo.getHead();
        if (head.isDetached())
            throw new StateException("Cannot undo while HEAD is detached.");
        MyStack<UndoRecord> stack = repo.getUndoStack();
        if (stack.isEmpty())
            throw new StateException("Nothing to undo.");
        UndoRecord record = stack.peek();
        if (!record.getBranchName().equals(head.getBranchName()))
            throw new StateException("Undo is only allowed on branch '" + record.getBranchName() + "'.");
        if (record.getCommitId() == null)
            throw new StateException("Cannot undo: previous branch position had no commit.");
        Commit target = context.resolveCommit(record.getCommitId());
        String currentId = repo.getRefs().get(head.getBranchName());
        BranchNode<Commit> node = repo.getBranches().get(head.getBranchName());
        if (!isCommitOnBranch(node, target.getId()))
            throw new StateException("Previous commit does not belong to the current branch.");
        if (!isAncestor(target.getId(), currentId))
            throw new StateException("Cannot undo because branch history has changed.");
        if (!confirmed)
            throw new StateException("Undo requires user confirmation.");
        stack.pop();
        context.getStorage().saveUndoStack(stack);
        applyReset(target, "hard");
        return "Undo completed. HEAD is now at " + target.getId().substring(0, 7) + ".";
    }

    private void rebuildBranchCommits(BranchNode<Commit> node, Commit target) {

        Repository repo = context.repo();
        MyArrayList<Commit> reversed = new MyArrayList<>();
        String forkId = node.getForkCommitId();
        String id = target.getId();
        while (id != null && !id.equals(forkId)) {
            Commit commit = repo.getCommits().get(id);
            if (commit == null)
                throw new StateException("Cannot rebuild branch history: missing commit.");
            reversed.add(commit);
            id = commit.getParentHash();
        }
        if (forkId != null && !forkId.equals(id))
            throw new StateException("Target commit does not belong to this branch.");
        if (forkId == null && id != null)
            throw new StateException("Invalid root branch history.");
        node.getCommits().clear();
        for (int i = reversed.size() - 1; i >= 0; i--)
            node.getCommits().addLast(reversed.get(i));
    }

    private boolean isCommitOnBranch(BranchNode<Commit> node, String commitId) {
        if (node == null)
            return false;
        Repository repo = context.repo();
        String forkId = node.getForkCommitId();
        String id = commitId;
        while (id != null && !id.equals(forkId)) {
            Commit commit = repo.getCommits().get(id);
            if (commit == null)
                return false;
            id = commit.getParentHash();
        }
        if (forkId == null)
            return id == null;
        return forkId.equals(id);
    }

    private void requireForkPointsKept(BranchNode<Commit> node, String targetId) {
        MyArrayList<BranchNode<Commit>> children = node.getChildren();
        for (int i = 0; i < children.size(); i++) {
            BranchNode<Commit> child = children.get(i);
            if (!CommitHistory.isAncestor(context.repo().getCommits(), child.getForkCommitId(), targetId))
                throw new StateException("Cannot move before the fork point of branch '" + child.getName() + "'.");
        }
    }
}
