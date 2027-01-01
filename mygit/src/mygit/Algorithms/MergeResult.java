package mygit.Algorithms;

public class MergeResult {
    private final String text;
    private final boolean conflict;

    MergeResult(String text, boolean conflict) {
        this.text = text;
        this.conflict = conflict;
    }

    public String getText() {
        return text;
    }

    public boolean isConflict() {
        return conflict;
    }
}
