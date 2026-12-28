package mygit.ServiceLayer;

import mygit.Core.Commit;
import mygit.Core.PullRequest;
import mygit.Core.Repository;
import mygit.Core.RequestStatus;
import mygit.DataStructures.BranchNode;
import mygit.DataStructures.MyArrayList;
import mygit.Exception.InvalidInputException;
import mygit.Exception.RemoteException;
import mygit.Exception.StateException;
import mygit.Storage.RepositoryStorage;
import mygit.Storage.StorageProvider;

public class PullRequestService {

    private final RepositoryContext context;
    private final StorageProvider provider;

    public PullRequestService(RepositoryContext context, StorageProvider provider) {
        this.context = context;
        this.provider = provider;
    }

    public String create(String source, String target, String title) {
        RepositoryStorage remoteStorage = openRemote();
        String text = title == null ? "" : title.trim();
        if (text.isEmpty())
            throw new InvalidInputException("A title is required: -m \"<title>\"");
        if (source.equals(target))
            throw new InvalidInputException("The source and the target branch must be different.");

        Repository remote = remoteStorage.load();
        String sourceTip = remoteTip(remote, source);
        String targetTip = remoteTip(remote, target);

        MyArrayList<PullRequest> all = remoteStorage.loadRequests();
        int maxId = 0;
        for (int i = 0; i < all.size(); i++) {
            PullRequest r = all.get(i);
            if (r.isOpen())
                throw new RemoteException("Pull request #" + r.getId()
                        + " is still open. Accept or reject it first.");
            if (r.getId() > maxId)
                maxId = r.getId();
        }

        if (sourceTip.equals(targetTip))
            throw new StateException("Nothing to merge: '" + source + "' and '" + target
                    + "' are at the same commit.");
        if (!CommitHistory.isAncestor(remote.getCommits(), targetTip, sourceTip))
            throw new StateException("Not a fast-forward: '" + target
                    + "' has commits that are not in '" + source + "'. Merge locally and push first.");

        PullRequest request = new PullRequest(maxId + 1, text, source, target, RequestStatus.OPEN);
        remoteStorage.saveRequest(request);
        return "Pull request #" + request.getId() + " created: " + source + " -> " + target;
    }

    public String[] list() {
        MyArrayList<PullRequest> all = openRemote().loadRequests();
        String[] lines = new String[all.size()];
        for (int i = 0; i < lines.length; i++) {
            PullRequest r = all.get(i);
            lines[i] = "#" + r.getId() + " [" + r.getStatus() + "] " + r.getTitle()
                    + " (" + r.getSourceBranch() + " -> " + r.getTargetBranch() + ")";
        }
        return lines;
    }

    public String reject(String rawId) {
        RepositoryStorage remoteStorage = openRemote();
        PullRequest request = findOpen(remoteStorage, rawId);
        request.setStatus(RequestStatus.REJECTED);
        remoteStorage.saveRequest(request);
        return "Pull request #" + request.getId() + " rejected";
    }

    public String accept(String rawId) {
        RepositoryStorage remoteStorage = openRemote();
        PullRequest request = findOpen(remoteStorage, rawId);

        Repository remote = remoteStorage.load();
        String sourceTip = remoteTip(remote, request.getSourceBranch());
        String targetTip = remoteTip(remote, request.getTargetBranch());
        if (!CommitHistory.isAncestor(remote.getCommits(), targetTip, sourceTip))
            throw new StateException("Cannot accept: '" + request.getTargetBranch()
                    + "' got new commits after the request was made (not a fast-forward). "
                    + "Merge locally, push, and open a new request.");

        BranchNode<Commit> node = remote.getBranches().get(request.getTargetBranch());
        remoteStorage.saveBranch(node, sourceTip);
        request.setStatus(RequestStatus.MERGED);
        remoteStorage.saveRequest(request);
        return "Pull request #" + request.getId() + " merged: '" + request.getTargetBranch()
                + "' now points to the last commit of '" + request.getSourceBranch() + "'";
    }

    private RepositoryStorage openRemote() {
        Repository repo = context.repo();
        if (!repo.getConfig().hasRemote())
            throw new RemoteException("No remote is set. Run: git remote <path>");
        RepositoryStorage storage = provider.repositoryAt(repo.getConfig().getRemotePath());
        if (!storage.exists())
            throw new RemoteException("Remote repository not found: " + repo.getConfig().getRemotePath()
                    + ". Run \"git push\" first.");
        return storage;
    }

    private static String remoteTip(Repository remote, String branch) {
        String tip = remote.getRefs().get(branch);
        if (tip == null)
            throw new RemoteException("Branch '" + branch + "' is not on the remote. Push it first.");
        return tip;
    }

    private static PullRequest findOpen(RepositoryStorage storage, String rawId) {
        int id;
        try {
            id = Integer.parseInt(rawId.trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException("Invalid pull request id: " + rawId);
        }
        MyArrayList<PullRequest> all = storage.loadRequests();
        for (int i = 0; i < all.size(); i++) {
            PullRequest r = all.get(i);
            if (r.getId() == id) {
                if (!r.isOpen())
                    throw new StateException("Pull request #" + id + " is not open (status: "
                            + r.getStatus() + ").");
                return r;
            }
        }
        throw new InvalidInputException("Pull request not found: #" + id);
    }
}