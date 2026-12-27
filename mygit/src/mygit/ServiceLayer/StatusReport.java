package mygit.ServiceLayer;

public class StatusReport {

    public final String branchLine;
    public final String mergeLine;
    public final String[] staged;
    public final String[] modified;
    public final String[] deleted;
    public final String[] untracked;

    public StatusReport(String branchLine, String mergeLine, String[] staged, String[] modified,
                        String[] deleted, String[] untracked) {
        this.branchLine = branchLine;
        this.mergeLine = mergeLine;
        this.staged = staged;
        this.modified = modified;
        this.deleted = deleted;
        this.untracked = untracked;
    }

    public boolean isClean() {
        return mergeLine == null && staged.length == 0 && modified.length == 0
                && deleted.length == 0 && untracked.length == 0;
    }
}