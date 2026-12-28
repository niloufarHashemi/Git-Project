package mygit.Core;

public class PullRequest {

    private final int id;
    private final String title;
    private final String sourceBranch;
    private final String targetBranch;
    private RequestStatus status;

    public PullRequest(int id, String title, String sourceBranch, String targetBranch,
                       RequestStatus status) {
        this.id = id;
        this.title = title;
        this.sourceBranch = sourceBranch;
        this.targetBranch = targetBranch;
        this.status = status;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getSourceBranch() { return sourceBranch; }
    public String getTargetBranch() { return targetBranch; }
    public RequestStatus getStatus() { return status; }

    public boolean isOpen() {
        return status == RequestStatus.OPEN;
    }

    public void setStatus(RequestStatus status) {
        this.status = status;
    }
}