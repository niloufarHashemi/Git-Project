package mygit.ServiceLayer;

public class CommitInfo {

    public final String id;
    public final String shortId;
    public final String author;
    public final String time;
    public final String message;
    public final String[] changes;

    public CommitInfo(String id, String author, String time, String message, String[] changes) {
        this.id = id;
        this.shortId = id.length() > 7 ? id.substring(0, 7) : id;
        this.author = author;
        this.time = time;
        this.message = message;
        this.changes = changes;
    }
}