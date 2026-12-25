package mygit.ServiceLayer;

import mygit.Core.*;
import mygit.DataStructures.*;
import mygit.Exception.*;
import mygit.Storage.*;

public class BranchService {

    private final RepositoryContext context;
    private final StatusService statusService;

    public BranchService(RepositoryContext context, StatusService statusService) {
        this.context = context;
        this.statusService = statusService;
    }

    public String createBranch(String name) {
        Repository repo = context.repo();
        Head head = repo.getHead();

        if (head.isDetached())
            throw new StateException("Cannot create a branch in detached HEAD state. Checkout a branch first.");
        if (repo.getCommits().isEmpty())
            throw new StateException("Cannot create a branch before the first commit.");
        if (!isValidName(name))
            throw new InvalidInputException("Invalid branch name: " + name + " (use only letters, digits, - and _)");
        if (repo.getBranches().has(name))
            throw new InvalidInputException("Branch already exists: " + name);
        String tip = repo.getRefs().get(head.getBranchName());
        if (tip == null)
            throw new StorageException("Current branch has no commit: " + head.getBranchName());

        BranchNode<Commit> node = repo.getBranches().addChild(name, head.getBranchName(), tip);
        repo.getRefs().set(name, tip);
        try {
            context.getStorage().saveBranch(node, tip);
        } catch (VcsException e) {
            context.reload();
            throw e;
        }
        return name;
    }

    public String[] listBranches() {
        Repository repo = context.repo();
        Head head = repo.getHead();
        MyArrayList<String> names = repo.getBranches().names();
        MyArrayList<String> lines = new MyArrayList<>();

        if (head.isDetached())
            lines.add("* (HEAD detached at " + shortId(head.getCommitId()) + ")");
        for (int i = 0; i < names.size(); i++) {
            boolean active = !head.isDetached() && names.get(i).equals(head.getBranchName());
            lines.add((active ? "* " : "  ") + names.get(i));
        }
        return ListUtil.toArray(lines);
    }

    public String checkout(String target) {
        Repository repo = context.repo();
        if (repo.getCommits().isEmpty())
            throw new StateException("No commits yet. Nothing to checkout.");
        String name = target == null ? "" : target.trim();
        if (name.isEmpty())
            throw new InvalidInputException("Usage: git checkout <branch_name | commit_id>");

        Head current = repo.getHead();
        Head newHead;
        Commit destination;

        if (repo.getBranches().has(name)) {
            if (!current.isDetached() && current.getBranchName().equals(name))
                return "Already on '" + name + "'";
            String tip = repo.getRefs().get(name);
            destination = tip == null ? null : repo.getCommits().get(tip);
            if (destination == null)
                throw new StorageException("Branch " + name + " points to a missing commit");
            newHead = Head.onBranch(name);
        }
        else {
            destination = context.resolveCommit(name);
            newHead = Head.detached(destination.getId());
        }
        requireClean();
        switchFiles(context.currentFiles(), destination.getFiles());
        repo.setHead(newHead);
        context.getStorage().saveHead(newHead);

        if (newHead.isDetached()) {
            return "HEAD is now at " + shortId(destination.getId()) + " "
                    + destination.getMessage() + " (detached)";
        }
        return "Switched to branch '" + name + "'";
    }

    private void requireClean() {
        StatusReport statusReport = statusService.status();
        if (!statusReport.isClean()) {
            throw new StateException("Cannot switch: you have uncommitted changes ("
                    + statusReport.getStaged().length + " staged, " + statusReport.getModified().length + " modified, "
                    + statusReport.getDeleted().length + " deleted, " + statusReport.getUntracked().length + " untracked). "
                    + "Commit or discard them first.");
        }
    }

    private void switchFiles(AVLTree<String, TrackedFile> from, AVLTree<String, TrackedFile> to) {
        WorkspaceStorage ws = context.getWorkspace();
        RepositoryStorage storage = context.getStorage();

        MyArrayList<String> writePaths = new MyArrayList<>();
        MyArrayList<byte[]> writeData = new MyArrayList<>();
        MyArrayList<TrackedFile> target = to.values();
        for (int i = 0; i < target.size(); i++) {
            TrackedFile t = target.get(i);
            TrackedFile old = from.get(t.getPath());
            if (old != null && old.getHash().equals(t.getHash()))
                continue;
            writePaths.add(t.getPath());
            writeData.add(storage.readCommitFile(t.getSourceCommitId(), t.getPath()));
        }

        MyArrayList<String> oldPaths = from.keys();
        for (int i = 0; i < oldPaths.size(); i++) {
            String p = oldPaths.get(i);
            if (!to.search(p) && ws.exists(p))
                ws.deleteFile(p);
        }

        for (int i = 0; i < writePaths.size(); i++)
            ws.writeBytes(writePaths.get(i), writeData.get(i));
    }

    private static boolean isValidName(String name) {
        if (name == null || name.isEmpty())
            return false;
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9') || c == '-' || c == '_';
            if (!ok)
                return false;
        }
        return true;
    }

    private static String shortId(String id) {
        return id.length() > 7 ? id.substring(0, 7) : id;
    }
}