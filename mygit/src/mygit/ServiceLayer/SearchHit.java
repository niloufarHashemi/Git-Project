package mygit.ServiceLayer;

public class SearchHit implements Comparable<SearchHit> {

    public final String id;
    public final String shortId;
    public final int score;
    public final long timestamp;
    public final String time;
    public final String message;

    public SearchHit(String id, int score, long timestamp, String time, String message) {
        this.id = id;
        this.shortId = id.length() > 7 ? id.substring(0, 7) : id;
        this.score = score;
        this.timestamp = timestamp;
        this.time = time;
        this.message = message;
    }

    @Override
    public int compareTo(SearchHit o) {
        if (score != o.score)
            return Integer.compare(score, o.score);
        if (timestamp != o.timestamp)
            return Long.compare(timestamp, o.timestamp);
        return o.id.compareTo(id);
    }
}