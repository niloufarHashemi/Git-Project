package mygit.Storage;

public class BranchRecord {
    private final String name;
    private final int seq;
    private final String tip;
    private final String parent;
    private final String fork;

    BranchRecord(String name, int seq, String tip, String parent, String fork) {
        this.name = name;
        this.seq = seq;
        this.tip = tip;
        this.parent = parent;
        this.fork = fork;
    }

    public String getName() {
        return name;
    }

    public int getSeq() {
        return seq;
    }

    public String getTip() {
        return tip;
    }

    public String getParent() {
        return parent;
    }

    public String getFork() {
        return fork;
    }
}
