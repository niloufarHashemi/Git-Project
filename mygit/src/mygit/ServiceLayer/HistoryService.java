package mygit.ServiceLayer;

import mygit.Core.*;
import mygit.DataStructures.*;
import mygit.Exception.*;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class HistoryService {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
    private final RepositoryContext context;
    private final PrefixSearchService prefixSearchService;

    public HistoryService(RepositoryContext context, PrefixSearchService prefixSearchService) {
        this.context = context;
        this.prefixSearchService = prefixSearchService;
    }

    public CommitInfo[] log() {
        Repository repo = context.repo();
        if (repo.getCommits().isEmpty())
            return new CommitInfo[0];
        Head head = repo.getHead();
        MyArrayList<Commit> list = head.isDetached() ? walkParents(repo, head.getCommitId())
                : repo.getBranches().history(head.getBranchName());

        CommitInfo[] result = new CommitInfo[list.size()];
        for (int i = 0; i < result.length; i++)
            result[i] = toInfo(list.get(i), new String[0]);
        return result;
    }

    public CommitInfo show(String idOrPrefix) {
        Commit c = context.resolveCommit(idOrPrefix);
        return toInfo(c, changedFiles(context.repo(), c));
    }

    public SearchHit[] search(String keyword) {
        String key = keyword == null ? "" : keyword.trim().toLowerCase();
        if (key.isEmpty())
            throw new InvalidInputException("Usage: git search \"<keyword>\"");
        Repository repo = context.repo();
        MyPriorityQueue<SearchHit> queue = new MyPriorityQueue<>();
        MyArrayList<Commit> all = repo.getCommits().values();
        for (int i = 0; i < all.size(); i++) {
            Commit c = all.get(i);
            int score = countOccurrences(c.getMessage().toLowerCase(), key);
            if (score > 0) {
                queue.add(new SearchHit(c.getId(), score, c.getTimestamp(),
                        formatTime(c.getTimestamp()), c.getMessage()));
            }
        }
        SearchHit[] result = new SearchHit[queue.size()];
        for (int i = 0; i < result.length; i++)
            result[i] = queue.removeMax();
        return result;
    }

    private static MyArrayList<Commit> walkParents(Repository repo, String startId) {
        MyArrayList<Commit> list = new MyArrayList<>();
        String current = startId;
        while (current != null) {
            Commit c = repo.getCommits().get(current);
            if (c == null)
                throw new StorageException("History is broken, missing commit: " + current);
            list.add(c);
            current = c.getParentHash();
        }
        return list;
    }

    private static String[] changedFiles(Repository repo, Commit c) {
        AVLTree<String, TrackedFile> parentFiles = new AVLTree<>();
        if (c.hasParent()) {
            Commit parent = repo.getCommits().get(c.getParentHash());
            if (parent == null)
                throw new StorageException("Parent commit is missing: " + c.getParentHash());
            parentFiles = parent.getFiles();
        }
        MyArrayList<String> lines = new MyArrayList<>();
        MyArrayList<String> paths = c.getFiles().keys();
        for (int i = 0; i < paths.size(); i++) {
            String p = paths.get(i);
            TrackedFile before = parentFiles.get(p);
            if (before == null)
                lines.add("new: " + p);
            else if (!before.getHash().equals(c.getFiles().get(p).getHash()))
                lines.add("modified: " + p);
        }
        MyArrayList<String> oldPaths = parentFiles.keys();
        for (int i = 0; i < oldPaths.size(); i++) {
            if (!c.getFiles().search(oldPaths.get(i)))
                lines.add("deleted: " + oldPaths.get(i));
        }
        return ListUtil.toArray(lines);
    }

    private static CommitInfo toInfo(Commit c, String[] changes) {
        return new CommitInfo(c.getId(), c.getAuthorName() + " <" + c.getAuthorEmail() + ">",
                formatTime(c.getTimestamp()), c.getMessage(), changes);
    }

    private static String formatTime(long millis) {
        return TIME_FORMAT.format(Instant.ofEpochMilli(millis));
    }

    private static int countOccurrences(String text, String key) {
        int count = 0;
        int from = 0;
        while (true) {
            int at = text.indexOf(key, from);
            if (at < 0)
                return count;
            count++;
            from = at + key.length();
        }
    }

    public SearchHit[] searchPrefix(String prefix) {

        String key = prefix == null ? "" : prefix.trim().toLowerCase();
        if (key.isEmpty())
            throw new InvalidInputException("Usage: git search --prefix \"<prefix>\"");
        Repository repo = context.repo();
        MyArrayList<String> ids = prefixSearchService.searchCommitIds(key);
        MyPriorityQueue<SearchHit> queue = new MyPriorityQueue<>();
        for (int i = 0; i < ids.size(); i++) {
            Commit commit = repo.getCommits().get(ids.get(i));
            if (commit == null)
                continue;
            queue.add(new SearchHit(commit.getId(), 1, commit.getTimestamp(), formatTime(commit.getTimestamp()),
                    commit.getMessage()));
        }
        SearchHit[] result = new SearchHit[queue.size()];
        for (int i = 0; i < result.length; i++)
            result[i] = queue.removeMax();
        return result;
    }

    public String[] searchBranchesByPrefix(String prefix) {
        return prefixSearchService.searchBranches(prefix);
    }
}