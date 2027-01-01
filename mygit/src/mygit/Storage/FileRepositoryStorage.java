package mygit.Storage;

import mygit.Core.*;
import mygit.DataStructures.*;
import mygit.Exception.*;
import java.nio.charset.StandardCharsets;

public class FileRepositoryStorage implements RepositoryStorage {

    private static final String REPO = FileManager.REPO_DIR;
    private static final String HEAD_FILE = REPO + "/HEAD";
    private static final String CONFIG_FILE = REPO + "/config";
    private static final String STAGING = REPO + "/staging";
    private static final String STAGING_INDEX = REPO + "/STAGING_INDEX";
    private static final String COMMITS = REPO + "/commits";
    private static final String HEADS = REPO + "/refs/heads";
    private static final String DEFAULT_BRANCH = "main";
    private static final String MERGE_STATE = REPO + "/MERGE_STATE";
    private static final String REQUESTS = REPO + "/pull-requests";
    private static final String UNDO_STACK = REPO + "/UNDO_STACK";
    private final FileManager files;

    public FileRepositoryStorage(FileManager files) {
        this.files = files;
    }

    @Override
    public boolean exists() {
        return files.isFile(HEAD_FILE);
    }

    @Override
    public void create() {
        files.makeDirectory(COMMITS);
        files.makeDirectory(STAGING);
        files.makeDirectory(HEADS);
        saveConfig(new Config());
        saveStaging(new StagingArea());
        writeBranch(DEFAULT_BRANCH, 0, "", "", "");
        saveHead(Head.onBranch(DEFAULT_BRANCH));          // last: marks the repository as complete
    }

    @Override
    public Repository load() {
        if (!exists())
            throw new RepositoryException("Not a mygit repository. Run \"git init\" first.");

        BST<String, Commit> commits = loadCommits();
        BranchTree<Commit> tree = new BranchTree<>();
        RefTable refs = new RefTable();
        MyArrayList<BranchRecord> records = loadBranchRecords();
        for (int i = 0; i < records.size(); i++)
            buildBranch(records.get(i), tree, refs, commits);
        Repository repo = new Repository(commits, tree, refs, loadHead(), loadConfig(), loadStaging(),
                loadUndoStack());
        repo.setMergeState(loadMergeState());
        return repo;
    }

    @Override
    public void saveHead(Head head) {
        String text = head.isDetached() ? head.getCommitId() : "ref: " + head.getBranchName();
        writeText(HEAD_FILE, text + "\n");
    }

    private Head loadHead() {
        String text = readText(HEAD_FILE).trim();
        if (text.isEmpty())
            throw new StorageException("HEAD file is empty (corrupted repository)");
        if (text.startsWith("ref: "))
            return Head.onBranch(text.substring(5));
        return Head.detached(text);
    }

    @Override
    public void saveConfig(Config config) {
        StringBuilder sb = new StringBuilder();
        if (config.hasUser()) {
            sb.append("name=").append(escape(config.getUserName())).append('\n');
            sb.append("email=").append(escape(config.getUserEmail())).append('\n');
        }
        if (config.hasRemote()) {
            sb.append("remote=").append(escape(config.getRemotePath())).append('\n');
        }
        writeText(CONFIG_FILE, sb.toString());
    }

    private Config loadConfig() {
        Config config = new Config();
        if (!files.isFile(CONFIG_FILE))
            return config;
        MyHashMap<String, String> kv = readKeyValues(CONFIG_FILE);
        String name = value(kv, "name");
        if (!name.isEmpty())
            config.setUser(unescape(name), unescape(value(kv, "email")));
        String remote = value(kv, "remote");
        if (!remote.isEmpty())
            config.setRemotePath(unescape(remote));
        return config;
    }

    @Override
    public void saveStaging(StagingArea staging) {
        StringBuilder sb = new StringBuilder();
        MyArrayList<StagedEntry> list = staging.entries();
        for (int i = 0; i < list.size(); i++) {
            StagedEntry e = list.get(i);
            sb.append(e.getType().name()).append('\t').append(e.getHash() == null ? "-" : e.getHash())
                    .append('\t').append(e.getPath()).append('\n');
        }
        writeText(STAGING_INDEX, sb.toString());
    }

    private StagingArea loadStaging() {
        StagingArea staging = new StagingArea();
        if (!files.isFile(STAGING_INDEX)) {
            return staging;
        }
        MyArrayList<String> lines = splitLines(readText(STAGING_INDEX));
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            int t1 = line.indexOf('\t');
            int t2 = t1 < 0 ? -1 : line.indexOf('\t', t1 + 1);
            if (t2 < 0)
                throw new StorageException("Staging index is corrupted: " + line);
            ChangeType type;
            try {
                type = ChangeType.valueOf(line.substring(0, t1));
            } catch (IllegalArgumentException e) {
                throw new StorageException("Staging index has an unknown change type: " + line, e);
            }
            String hash = line.substring(t1 + 1, t2);
            String path = line.substring(t2 + 1);
            staging.stage(new StagedEntry(path, type, hash.equals("-") ? null : hash));
        }
        return staging;
    }

    @Override
    public void writeStagedContent(String path, byte[] content) {
        files.writeBytes(STAGING + "/" + path, content);
    }

    @Override
    public byte[] readStagedContent(String path) {
        return files.readBytes(STAGING + "/" + path);
    }

    @Override
    public void deleteStagedContent(String path) {
        files.deleteFile(STAGING + "/" + path);
    }

    @Override
    public void clearStaging() {
        files.deleteTree(STAGING);
        files.makeDirectory(STAGING);
        saveStaging(new StagingArea());
    }

    @Override
    public void saveCommit(Commit c) {
        String dir = COMMITS + "/" + checkName(c.getId());
        StringBuilder list = new StringBuilder();
        MyArrayList<TrackedFile> tracked = c.getFiles().values();
        for (int i = 0; i < tracked.size(); i++) {
            TrackedFile f = tracked.get(i);
            list.append(f.getHash()).append('\t').append(f.getSourceCommitId()).append('\t')
                    .append(f.getPath()).append('\n');
        }
        writeText(dir + "/filelist", list.toString());
        StringBuilder meta = new StringBuilder();
        meta.append("parent=").append(c.hasParent() ? c.getParentHash() : "").append('\n');
        if (c.getSecondParentHash() != null)
            meta.append("parent2=").append(c.getSecondParentHash()).append('\n');
        meta.append("authorName=").append(escape(c.getAuthorName())).append('\n');
        meta.append("authorEmail=").append(escape(c.getAuthorEmail())).append('\n');
        meta.append("timestamp=").append(c.getTimestamp()).append('\n');
        meta.append("message=").append(escape(c.getMessage())).append('\n');
        writeText(dir + "/meta", meta.toString());
    }

    @Override
    public void writeCommitFile(String commitId, String path, byte[] content) {
        files.writeBytes(COMMITS + "/" + checkName(commitId) + "/files/" + path, content);
    }

    @Override
    public byte[] readCommitFile(String commitId, String path) {
        return files.readBytes(COMMITS + "/" + checkName(commitId) + "/files/" + path);
    }

    private BST<String, Commit> loadCommits() {
        BST<String, Commit> commits = new BST<>();
        MyArrayList<String> ids = files.listChildren(COMMITS);
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            if (files.isFile(COMMITS + "/" + id + "/meta"))
                commits.put(id, loadCommit(id));
        }
        return commits;
    }

    private Commit loadCommit(String id) {
        String dir = COMMITS + "/" + checkName(id);
        MyHashMap<String, String> meta = readKeyValues(dir + "/meta");
        long timestamp;
        try {
            timestamp = Long.parseLong(value(meta, "timestamp"));
        } catch (NumberFormatException e) {
            throw new StorageException("Commit " + id + " has an invalid timestamp", e);
        }
        String parent = value(meta, "parent");
        AVLTree<String, TrackedFile> tree = new AVLTree<>();
        if (files.isFile(dir + "/filelist")) {
            MyArrayList<String> lines = splitLines(readText(dir + "/filelist"));
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                int t1 = line.indexOf('\t');
                int t2 = t1 < 0 ? -1 : line.indexOf('\t', t1 + 1);
                if (t2 < 0)
                    throw new StorageException("File list of commit " + id + " is corrupted");
                String path = line.substring(t2 + 1);
                tree.put(path, new TrackedFile(path, line.substring(0, t1), line.substring(t1 + 1, t2)));
            }
        }
        String second = meta.get("parent2");
        return new Commit(id, parent.isEmpty() ? null : parent, second, unescape(value(meta, "authorName")),
                unescape(value(meta, "authorEmail")), timestamp, unescape(value(meta, "message")), tree);
    }

    @Override
    public void saveBranch(BranchNode<Commit> node, String tipCommitId) {
        String name = checkName(node.getName());
        int seq = files.isFile(HEADS + "/" + name) ? readBranch(name).getSeq() : files.listChildren(HEADS).size();
        writeBranch(name, seq, tipCommitId == null ? "" : tipCommitId,
                node.getParent() == null ? "" : node.getParent().getName(),
                node.getForkCommitId() == null ? "" : node.getForkCommitId());
    }

    private void writeBranch(String name, int seq, String tip, String parent, String fork) {
        String text = "seq=" + seq + "\n" + "commit=" + tip + "\n" + "parent=" + parent + "\n"
                + "fork=" + fork + "\n";
        writeText(HEADS + "/" + checkName(name), text);
    }

    private BranchRecord readBranch(String name) {
        MyHashMap<String, String> kv = readKeyValues(HEADS + "/" + checkName(name));
        int seq;
        try {
            seq = Integer.parseInt(value(kv, "seq"));
        } catch (NumberFormatException e) {
            throw new StorageException("Branch file is corrupted: " + name, e);
        }
        return new BranchRecord(name, seq, value(kv, "commit"), value(kv, "parent"), value(kv, "fork"));
    }

    private MyArrayList<BranchRecord> loadBranchRecords() {
        MyArrayList<BranchRecord> sorted = new MyArrayList<>();
        MyArrayList<String> names = files.listChildren(HEADS);
        for (int i = 0; i < names.size(); i++) {
            BranchRecord rec = readBranch(names.get(i));
            int pos = sorted.size();
            while (pos > 0 && sorted.get(pos - 1).getSeq() > rec.getSeq())
                pos--;
            sorted.add(pos, rec);
        }
        return sorted;
    }

    private void buildBranch(BranchRecord rec, BranchTree<Commit> tree, RefTable refs, BST<String, Commit> commits) {
        BranchNode<Commit> node = rec.getParent().isEmpty() ? tree.addRoot(rec.getName()) :
                tree.addChild(rec.getName(), rec.getParent(), rec.getFork());
        MyArrayList<Commit> own = new MyArrayList<>();
        String current = rec.getTip();
        while (!current.isEmpty() && !current.equals(rec.getFork())) {
            Commit c = commits.get(current);
            if (c == null)
                throw new StorageException("Branch " + rec.getName() + " points to a missing commit: " + current);
            own.add(c);
            current = c.hasParent() ? c.getParentHash() : "";
        }
        if (!rec.getFork().isEmpty() && !current.equals(rec.getFork()))
            throw new StorageException("Branch data is corrupted (fork point not reachable): " + rec.getName());
        for (int i = own.size() - 1; i >= 0; i--)
            node.getCommits().addLast(own.get(i));
        if (!rec.getTip().isEmpty())
            refs.set(rec.getName(), rec.getTip());
    }

    private String readText(String path) {
        return new String(files.readBytes(path), StandardCharsets.UTF_8);
    }

    private void writeText(String path, String text) {
        files.writeBytes(path, text.getBytes(StandardCharsets.UTF_8));
    }

    private MyHashMap<String, String> readKeyValues(String path) {
        MyHashMap<String, String> map = new MyHashMap<>();
        MyArrayList<String> lines = splitLines(readText(path));
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            int eq = line.indexOf('=');
            if (eq > 0)
                map.put(line.substring(0, eq), line.substring(eq + 1));
        }
        return map;
    }

    private static String value(MyHashMap<String, String> map, String key) {
        String v = map.get(key);
        return v == null ? "" : v;
    }

    private static MyArrayList<String> splitLines(String text) {
        MyArrayList<String> out = new MyArrayList<>();
        int start = 0;
        while (start < text.length()) {
            int end = text.indexOf('\n', start);
            if (end < 0)
                end = text.length();
            String line = text.substring(start, end);
            if (line.endsWith("\r"))
                line = line.substring(0, line.length() - 1);
            if (!line.isEmpty())
                out.add(line);
            start = end + 1;
        }
        return out;
    }

    private static String escape(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\')
                sb.append("\\\\");
            else if (c == '\n')
                sb.append("\\n");
            else if (c == '\r')
                sb.append("\\r");
            else
                sb.append(c);
        }
        return sb.toString();
    }

    private static String unescape(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(++i);
                if (next == 'n')
                    sb.append('\n');
                else if (next == 'r')
                    sb.append('\r');
                else
                    sb.append(next);
            }
            else sb.append(c);
        }
        return sb.toString();
    }

    private static String checkName(String name) {
        boolean ok = name != null && !name.isEmpty();
        for (int i = 0; ok && i < name.length(); i++) {
            char c = name.charAt(i);
            ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') ||
                    (c >= '0' && c <= '9') || c == '-' || c == '_';
        }
        if (!ok)
            throw new InvalidInputException("Invalid name: " + name);
        return name;
    }

    @Override
    public void saveMergeState(MergeState s) {
        StringBuilder sb = new StringBuilder();
        sb.append("source=").append(escape(s.getSourceBranch())).append('\n');
        sb.append("base=").append(s.getBaseCommitId()).append('\n');
        sb.append("sourceCommit=").append(s.getSourceCommitId()).append('\n');
        MyArrayList<String> conflicts = s.getConflicts();
        for (int i = 0; i < conflicts.size(); i++)
            sb.append("conflict=").append(escape(conflicts.get(i))).append('\n');
        writeText(MERGE_STATE, sb.toString());
    }

    @Override
    public void clearMergeState() {
        files.deleteFile(MERGE_STATE);
    }

    private MergeState loadMergeState() {
        if (!files.isFile(MERGE_STATE))
            return null;
        String source = "";
        String base = "";
        String sourceCommit = "";
        MyArrayList<String> conflicts = new MyArrayList<>();
        MyArrayList<String> lines = splitLines(readText(MERGE_STATE));
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            int eq = line.indexOf('=');
            if (eq <= 0)
                continue;
            String key = line.substring(0, eq);
            String val = line.substring(eq + 1);
            switch (key) {
                case "source" -> source = unescape(val);
                case "base" -> base = val;
                case "sourceCommit" -> sourceCommit = val;
                case "conflict" -> conflicts.add(unescape(val));
            }
        }
        if (source.isEmpty() || base.isEmpty() || sourceCommit.isEmpty())
            throw new StorageException("MERGE_STATE file is corrupted");
        return new MergeState(source, base, sourceCommit, conflicts);
    }

    @Override
    public void saveRequest(PullRequest r) {
        String text = "id=" + r.getId() + "\n"
                + "title=" + escape(r.getTitle()) + "\n"
                + "source=" + escape(r.getSourceBranch()) + "\n"
                + "target=" + escape(r.getTargetBranch()) + "\n"
                + "status=" + r.getStatus().name() + "\n";
        writeText(REQUESTS + "/" + r.getId(), text);
    }

    @Override
    public MyArrayList<PullRequest> loadRequests() {
        MyArrayList<PullRequest> sorted = new MyArrayList<>();
        MyArrayList<String> names = files.listChildren(REQUESTS);
        for (int i = 0; i < names.size(); i++) {
            MyHashMap<String, String> kv = readKeyValues(REQUESTS + "/" + names.get(i));
            int id;
            RequestStatus status;
            try {
                id = Integer.parseInt(value(kv, "id"));
                status = RequestStatus.valueOf(value(kv, "status"));
            } catch (IllegalArgumentException e) {
                throw new StorageException("Pull request file is corrupted: " + names.get(i), e);
            }
            PullRequest r = new PullRequest(id, unescape(value(kv, "title")),
                    unescape(value(kv, "source")), unescape(value(kv, "target")), status);
            int pos = sorted.size();
            while (pos > 0 && sorted.get(pos - 1).getId() > id)
                pos--;
            sorted.add(pos, r);
        }
        return sorted;
    }

    @Override
    public MyStack<UndoRecord> loadUndoStack() {
        MyStack<UndoRecord> stack = new MyStack<>();
        if (!files.isFile(UNDO_STACK))
            return stack;
        MyArrayList<String> lines = splitLines(readText(UNDO_STACK));
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            int separator = line.indexOf(' ');
            if (separator <= 0 || separator == line.length() - 1)
                throw new StorageException("UNDO_STACK file is corrupted.");
            String branchName = line.substring(0, separator);
            String commitId = line.substring(separator + 1);
            if (commitId.equals("-"))
                stack.push(new UndoRecord(branchName, null));
            else
                stack.push(new UndoRecord(branchName, commitId));
        }
        return stack;
    }

    @Override
    public void saveUndoStack(MyStack<UndoRecord> stack) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < stack.size(); i++) {
            UndoRecord record = stack.getFromBottom(i);
            sb.append(record.getBranchName()).append(' ').append(record.getCommitId() == null ? "-" :
                            record.getCommitId()).append('\n');
        }
        writeText(UNDO_STACK, sb.toString());
    }
}