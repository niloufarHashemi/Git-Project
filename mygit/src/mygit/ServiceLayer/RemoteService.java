package mygit.ServiceLayer;

import mygit.Core.Commit;
import mygit.Core.Config;
import mygit.Core.Head;
import mygit.Core.Repository;
import mygit.Core.TrackedFile;
import mygit.DataStructures.AVLTree;
import mygit.DataStructures.BST;
import mygit.DataStructures.BranchNode;
import mygit.DataStructures.MyArrayList;
import mygit.Exception.InvalidInputException;
import mygit.Exception.RemoteException;
import mygit.Exception.StateException;
import mygit.Exception.StorageException;
import mygit.Exception.VcsException;
import mygit.Storage.RepositoryStorage;
import mygit.Storage.StorageProvider;
import mygit.Storage.WorkspaceStorage;

public class RemoteService {

    private final RepositoryContext context;
    private final StatusService statusService;
    private final StorageProvider provider;
    private final FileSwitcher switcher;

    public RemoteService(RepositoryContext context, StatusService statusService,
                         StorageProvider provider) {
        this.context = context;
        this.statusService = statusService;
        this.provider = provider;
        this.switcher = new FileSwitcher(context);
    }

    public String currentRemote() {
        Config config = context.repo().getConfig();
        return config.hasRemote() ? config.getRemotePath() : null;
    }

    public String setRemote(String rawPath) {
        Repository repo = context.repo();
        String abs = provider.resolve(context.getRootPath(), rawPath);

        if (provider.isInside(context.getRootPath(), abs))
            throw new RemoteException("The remote must be outside of this project folder.");
        RepositoryStorage remote = provider.repositoryAt(abs);
        if (!remote.exists() && !provider.isMissingOrEmpty(abs))
            throw new RemoteException("Folder is not empty and is not a mygit repository: " + abs);

        repo.getConfig().setRemotePath(abs);
        context.getStorage().saveConfig(repo.getConfig());
        return abs;
    }

    public String cloneRepository(String rawSource, String rawTarget) {
        String base = context.getRootPath();
        String sourcePath = provider.resolve(base, rawSource);
        String targetPath = provider.resolve(base, rawTarget);

        RepositoryStorage sourceStorage = provider.repositoryAt(sourcePath);
        if (!sourceStorage.exists())
            throw new RemoteException("Not a mygit repository: " + sourcePath);
        if (provider.isInside(sourcePath, targetPath) || provider.isInside(targetPath, sourcePath))
            throw new InvalidInputException("The target folder and the source folder must be separate.");
        if (!provider.isMissingOrEmpty(targetPath))
            throw new InvalidInputException("The target folder must not exist or must be empty: " + targetPath);

        Repository source = sourceStorage.load();
        RepositoryStorage targetStorage = provider.repositoryAt(targetPath);
        WorkspaceStorage targetWorkspace = provider.workspaceAt(targetPath);

        targetStorage.create();

        MyArrayList<Commit> all = source.getCommits().values();
        for (int i = 0; i < all.size(); i++)
            copyCommit(all.get(i), sourceStorage, targetStorage);

        MyArrayList<String> names = source.getBranches().names();
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            targetStorage.saveBranch(source.getBranches().get(name), source.getRefs().get(name));
        }

        Config config = new Config();
        config.setRemotePath(sourcePath);
        targetStorage.saveConfig(config);

        String mainTip = source.getRefs().get("main");
        int fileCount = 0;
        if (mainTip != null) {
            MyArrayList<TrackedFile> files = source.getCommits().get(mainTip).getFiles().values();
            for (int i = 0; i < files.size(); i++) {
                TrackedFile f = files.get(i);
                targetWorkspace.writeBytes(f.getPath(),
                        sourceStorage.readCommitFile(f.getSourceCommitId(), f.getPath()));
                fileCount++;
            }
        }

        context.rebind(targetStorage, targetWorkspace, targetPath);
        return "Cloned " + all.size() + " commit(s) and " + fileCount + " file(s) into " + targetPath
                + "\nNow working in the new repository. Run \"git register\" to set your author.";
    }

    public String push(String branchName) {
        Repository repo = context.repo();
        String remotePath = requireRemote(repo);
        context.requireNoMerge();
        if (repo.getCommits().isEmpty())
            throw new StateException("No commits yet. Nothing to push.");

        String name = branchName == null ? "" : branchName.trim();
        BranchNode<Commit> node = repo.getBranches().get(name);
        if (node == null)
            throw new InvalidInputException("Branch not found: " + name);
        String tip = repo.getRefs().get(name);
        if (tip == null)
            throw new StateException("Branch '" + name + "' has no commits yet.");

        RepositoryStorage remoteStorage = provider.repositoryAt(remotePath);
        if (!remoteStorage.exists()) {
            if (!provider.isMissingOrEmpty(remotePath))
                throw new RemoteException("Remote folder is not a mygit repository: " + remotePath);
            remoteStorage.create();
        }
        Repository remote = remoteStorage.load();

        String remoteTip = remote.getRefs().get(name);
        if (remoteTip != null) {
            if (remoteTip.equals(tip))
                return "Everything up to date";
            if (!CommitHistory.isAncestor(repo.getCommits(), remoteTip, tip))
                throw new RemoteException("Push rejected: the remote branch '" + name
                        + "' has commits you do not have. Run: git pull " + name);
        }

        BranchNode<Commit> parent = node.getParent();
        if (parent != null && !remote.getBranches().has(name)) {
            String parentTip = remote.getRefs().get(parent.getName());
            if (parentTip == null || !CommitHistory.isAncestor(remote.getCommits(), node.getForkCommitId(), parentTip))
                throw new RemoteException("Push the parent branch '" + parent.getName()
                        + "' first. It must contain the commit where '" + name + "' started.");
        }


        MyArrayList<Commit> fresh = new MyArrayList<>();
        String current = tip;
        while (current != null && !remote.getCommits().search(current)) {
            Commit c = repo.getCommits().get(current);
            if (c == null)
                throw new StorageException("History is broken, missing commit: " + current);
            fresh.add(c);
            current = c.getParentHash();
        }
        for (int i = fresh.size() - 1; i >= 0; i--)
            copyCommit(fresh.get(i), context.getStorage(), remoteStorage);

        remoteStorage.saveBranch(node, tip);
        return "Pushed " + fresh.size() + " new commit(s) of '" + name + "' to " + remotePath;
    }

    public String pull(String branchName) {
        Repository repo = context.repo();
        String remotePath = requireRemote(repo);
        context.requireNoMerge();
        statusService.requireClean("pull");

        String name = branchName == null ? "" : branchName.trim();
        if (name.isEmpty())
            throw new InvalidInputException("Usage: git pull <branch_name>");

        RepositoryStorage remoteStorage = provider.repositoryAt(remotePath);
        if (!remoteStorage.exists())
            throw new RemoteException("Remote repository not found: " + remotePath);
        Repository remote = remoteStorage.load();

        String remoteTip = remote.getRefs().get(name);
        if (remoteTip == null)
            throw new RemoteException("Branch not found on the remote: " + name);

        BranchNode<Commit> local = repo.getBranches().get(name);
        String localTip = repo.getRefs().get(name);
        if (localTip != null) {
            if (localTip.equals(remoteTip))
                return "Already up to date";
            if (!CommitHistory.isAncestor(remote.getCommits(), localTip, remoteTip)) {
                if (!remote.getCommits().search(localTip))
                    throw new StateException("You have commits that were not pushed. Run: git push " + name);
                throw new RemoteException("Cannot pull: local and remote '" + name + "' have diverged.");
            }
        }

        BranchNode<Commit> remoteNode = remote.getBranches().get(name);
        BranchNode<Commit> remoteParent = remoteNode.getParent();
        if (local == null) {
            if (remoteParent == null)
                throw new RemoteException("The remote branch '" + name + "' has no parent information.");
            String parentTip = repo.getRefs().get(remoteParent.getName());
            if (parentTip == null
                    || !CommitHistory.isAncestor(repo.getCommits(), remoteNode.getForkCommitId(), parentTip))
                throw new StateException("Pull the parent branch '" + remoteParent.getName()
                        + "' first. It must contain the commit where '" + name + "' started.");
        }

        MyArrayList<Commit> fresh = new MyArrayList<>();
        String current = remoteTip;
        while (current != null && !repo.getCommits().search(current)) {
            Commit c = remote.getCommits().get(current);
            if (c == null)
                throw new StorageException("Remote history is broken, missing commit: " + current);
            fresh.add(c);
            current = c.getParentHash();
        }

        Head head = repo.getHead();
        boolean active = !head.isDetached() && head.getBranchName().equals(name);
        int added;
        try {
            for (int i = fresh.size() - 1; i >= 0; i--) {
                copyCommit(fresh.get(i), remoteStorage, context.getStorage());
                repo.getCommits().put(fresh.get(i).getId(), fresh.get(i));
            }
            if (active) {
                AVLTree<String, TrackedFile> from = context.currentFiles();
                AVLTree<String, TrackedFile> to = repo.getCommits().get(remoteTip).getFiles();
                switcher.switchFiles(from, to);
            }
            if (local == null) {
                local = repo.getBranches().addChild(name, remoteParent.getName(),
                        remoteNode.getForkCommitId());
                added = fillOwnCommits(repo.getCommits(), local, remoteTip);
            } else {
                added = appendCommits(repo.getCommits(), local, localTip, remoteTip);
            }
            repo.getRefs().set(name, remoteTip);
            context.getStorage().saveBranch(local, remoteTip);
        } catch (VcsException e) {
            context.reload();                                 // memory must match the disk again
            throw e;
        }
        return "Pulled " + added + " new commit(s) into '" + name + "'"
                + (active ? " and updated the Working Area" : "");
    }

    private String requireRemote(Repository repo) {
        if (!repo.getConfig().hasRemote())
            throw new RemoteException("No remote is set. Run: git remote <path>");
        return repo.getConfig().getRemotePath();
    }

    private void copyCommit(Commit c, RepositoryStorage from, RepositoryStorage to) {
        MyArrayList<TrackedFile> files = c.getFiles().values();
        for (int i = 0; i < files.size(); i++) {
            TrackedFile f = files.get(i);
            if (f.getSourceCommitId().equals(c.getId()))
                to.writeCommitFile(c.getId(), f.getPath(), from.readCommitFile(c.getId(), f.getPath()));
        }
        to.saveCommit(c);
    }

    private static int appendCommits(BST<String, Commit> commits, BranchNode<Commit> node,
                                     String after, String tip) {
        MyArrayList<Commit> chain = new MyArrayList<>();
        String current = tip;
        while (current != null && !current.equals(after)) {
            Commit c = commits.get(current);
            if (c == null)
                throw new StorageException("History is broken, missing commit: " + current);
            chain.add(c);
            current = c.getParentHash();
        }
        for (int i = chain.size() - 1; i >= 0; i--)
            node.getCommits().addLast(chain.get(i));
        return chain.size();
    }

    private static int fillOwnCommits(BST<String, Commit> commits, BranchNode<Commit> node, String tip) {
        MyArrayList<Commit> own = new MyArrayList<>();
        String current = tip;
        while (current != null && !current.equals(node.getForkCommitId())) {
            Commit c = commits.get(current);
            if (c == null)
                throw new StorageException("History is broken, missing commit: " + current);
            own.add(c);
            current = c.getParentHash();
        }
        for (int i = own.size() - 1; i >= 0; i--)
            node.getCommits().addLast(own.get(i));
        return own.size();
    }
}