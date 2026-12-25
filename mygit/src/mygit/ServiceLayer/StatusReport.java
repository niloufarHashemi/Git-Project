package mygit.ServiceLayer;

public class StatusReport {

    private final String branchLine;
    private final String[] staged;
    private final String[] modified;
    private final String[] deleted;
    private final String[] untracked;

    public StatusReport(String branchLine, String[] staged, String[] modified,
                        String[] deleted, String[] untracked) {
        this.branchLine = branchLine;
        this.staged = staged;
        this.modified = modified;
        this.deleted = deleted;
        this.untracked = untracked;
    }

    public boolean isClean() {
        return staged.length == 0 && modified.length == 0
                && deleted.length == 0 && untracked.length == 0;
    }

    public String getBranchLine() {
        return branchLine;
    }

    public String[] getStaged() {
        return staged;
    }

    public String[] getModified() {
        return modified;
    }

    public String[] getDeleted() {
        return deleted;
    }

    public String[] getUntracked() {
        return untracked;
    }
}