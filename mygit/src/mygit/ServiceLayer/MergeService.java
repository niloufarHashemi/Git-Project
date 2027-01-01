package mygit.ServiceLayer;

import mygit.Algorithms.DiffEngine;
import mygit.Algorithms.Hasher;
import mygit.Algorithms.MergeResult;
import mygit.Core.*;
import mygit.DataStructures.*;
import mygit.Exception.*;
import mygit.Storage.RepositoryStorage;
import mygit.Storage.WorkspaceStorage;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

public class MergeService {

    private final RepositoryContext context;
    private final StatusService statusService;
    private final CommitService commitService;
    private final ChangeApplier applier;
    private final Hasher hasher;
    private final DiffEngine diffEngine = new DiffEngine();

    public MergeService(RepositoryContext context, StatusService statusService,
                        CommitService commitService, Hasher hasher) {
        this.context = context;
        this.statusService = statusService;
        this.commitService = commitService;
        this.hasher = hasher;
        this.applier = new ChangeApplier(context);
    }

    public String merge(String sourceName) {
        Repository repo = context.repo();
        Head head = repo.getHead();

        if (repo.getCommits().isEmpty())
            throw new StateException("No commits yet. Nothing to merge.");
        context.requireNoMerge();
        if (head.isDetached())
            throw new StateException("Cannot merge in detached HEAD state. Checkout a branch first.");
        String source = sourceName == null ? "" : sourceName.trim();
        if (!repo.getBranches().has(source))
            throw new InvalidInputException("Branch not found: " + source);
        String targetName = head.getBranchName();
        if (source.equals(targetName))
            throw new InvalidInputException("Cannot merge a branch into itself.");
        if (!repo.getConfig().hasUser())
            throw new StateException("Author is not set. Run: git register <name> <email>");
        statusService.requireClean();

        String targetTip = repo.getRefs().get(targetName);
        String sourceTip = repo.getRefs().get(source);
        if (targetTip == null || sourceTip == null)
            throw new StorageException("A branch has no commit: " + targetName + " / " + source);
        String baseId = context.commonAncestor(targetTip, sourceTip);
        if (baseId == null)
            throw new StateException("The two branches have no common ancestor.");
        if (baseId.equals(sourceTip))
            return "Already up to date";

        AVLTree<String, TrackedFile> base = commitOf(baseId).getFiles();
        AVLTree<String, TrackedFile> theirs = commitOf(sourceTip).getFiles();
        AVLTree<String, TrackedFile> ours = commitOf(targetTip).getFiles();

        MyArrayList<String> paths = new MyArrayList<>();
        MyArrayList<String> baseHashes = new MyArrayList<>();
        MyArrayList<String> sourceHashes = new MyArrayList<>();

        MyArrayList<String> sourcePaths = theirs.keys();
        for (int i = 0; i < sourcePaths.size(); i++) {
            String p = sourcePaths.get(i);
            TrackedFile s = theirs.get(p);
            TrackedFile b = base.get(p);
            if (b == null || !b.getHash().equals(s.getHash())) {
                paths.add(p);
                baseHashes.add(b == null ? null : b.getHash());
                sourceHashes.add(s.getHash());
            }
        }
        MyArrayList<String> basePaths = base.keys();
        for (int i = 0; i < basePaths.size(); i++) {
            String p = basePaths.get(i);
            if (!theirs.search(p)) {
                paths.add(p);
                baseHashes.add(base.get(p).getHash());
                sourceHashes.add(null);
            }
        }

        MyArrayList<String> applyPaths = new MyArrayList<>();
        MyArrayList<String> applyHashes = new MyArrayList<>();
        MyArrayList<byte[]> applyData = new MyArrayList<>();
        MyArrayList<String> conflictPaths = new MyArrayList<>();
        MyArrayList<byte[]> conflictData = new MyArrayList<>();

        for (int i = 0; i < paths.size(); i++) {
            String p = paths.get(i);
            String bh = baseHashes.get(i);
            String sh = sourceHashes.get(i);
            TrackedFile t = ours.get(p);
            String th = t == null ? null : t.getHash();

            if (same(th, sh))
                continue;
            if (same(th, bh)) {
                applyPaths.add(p);
                applyHashes.add(sh);
                applyData.add(sh == null ? null : readFile(theirs.get(p)));
            } else {
                byte[] merged = null;
                boolean conflict = true;
                if (t != null && sh != null) {
                    byte[] o = readFile(t);
                    byte[] s = readFile(theirs.get(p));
                    byte[] b = bh == null ? new byte[0] : readFile(base.get(p));
                    if (!DiffService.isBinary(o) && !DiffService.isBinary(s) && !DiffService.isBinary(b)) {
                        MergeResult result = diffEngine.merge(utf8(b), utf8(o), utf8(s));
                        merged = result.getText().getBytes(StandardCharsets.UTF_8);
                        conflict = result.isConflict();
                    }
                }
                if (conflict) {
                    conflictPaths.add(p);
                    conflictData.add(merged != null ? merged : conflictText(t, theirs.get(p)));
                } else {
                    String mergedHash = hasher.hashBlob(merged);
                    if (!mergedHash.equals(th)) {
                        applyPaths.add(p);
                        applyHashes.add(mergedHash);
                        applyData.add(merged);
                    }
                }
            }
        }

        Repository current = repo;
        try {
            if (!conflictPaths.isEmpty()) {
                MergeState state = new MergeState(source, baseId, sourceTip, conflictPaths);
                current.setMergeState(state);
                context.getStorage().saveMergeState(state);
            }
            for (int i = 0; i < applyPaths.size(); i++)
                applier.apply(applyPaths.get(i), applyHashes.get(i), applyData.get(i));
            for (int i = 0; i < conflictPaths.size(); i++)
                context.getWorkspace().writeBytes(conflictPaths.get(i), conflictData.get(i));
            context.getStorage().saveStaging(current.getStaging());
        } catch (VcsException e) {
            context.reload();
            throw e;
        }

        if (!conflictPaths.isEmpty()) {
            StringBuilder sb = new StringBuilder("Merge stopped, conflicts in:");
            for (int i = 0; i < conflictPaths.size(); i++)
                sb.append("\n  ").append(conflictPaths.get(i));
            sb.append("\nResolve each with: git conflict resolve <file> -use <ours|theirs|manual>");
            throw new MergeConflictException(sb.toString());
        }
        return commitService.commitMerge(mergeMessage(source, targetName), sourceTip);
    }

    public String resolve(String rawPath, String mode) {
        Repository repo = context.repo();
        MergeState state = repo.getMergeState();
        if (state == null)
            throw new StateException("No merge in progress.");
        WorkspaceStorage ws = context.getWorkspace();
        String p = ws.cleanPath(rawPath);
        if (!state.hasConflict(p))
            throw new InvalidInputException("File is not in conflict: " + rawPath);
        String hash;
        byte[] data;
        switch (mode) {
            case "ours" -> {
                TrackedFile f = context.currentFiles().get(p);
                hash = f == null ? null : f.getHash();
                data = f == null ? null : readFile(f);
            }
            case "theirs" -> {
                TrackedFile f = commitOf(state.getSourceCommitId()).getFiles().get(p);
                hash = f == null ? null : f.getHash();
                data = f == null ? null : readFile(f);
            }
            case "manual" -> {
                if (ws.isFile(p)) {
                    data = ws.readBytes(p);
                    if (hasMarkers(new String(data, StandardCharsets.UTF_8))) {
                        throw new InvalidInputException("File still contains conflict markers: " + p);
                    }
                    hash = hasher.hashBlob(data);
                } else {
                    hash = null;
                    data = null;
                }
            }
            default -> throw new InvalidInputException("Unknown option: " + mode + " (use ours, theirs or manual)");
        }

        try {
            applier.apply(p, hash, data);
            state.removeConflict(p);
            context.getStorage().saveStaging(repo.getStaging());

            if (state.isResolved()) {
                String line = commitService.commitMerge(mergeMessage(state.getSourceBranch(),
                                repo.getHead().getBranchName()), state.getSourceCommitId());
                repo.setMergeState(null);
                context.getStorage().clearMergeState();
                return "Resolved " + p + "\n" + line;
            }
            context.getStorage().saveMergeState(state);
        } catch (VcsException e) {
            context.reload();
            throw e;
        }
        return "Resolved " + p + " (" + state.getConflicts().size() + " conflict(s) left)";
    }

    public String abort() {
        Repository repo = context.repo();
        MergeState state = repo.getMergeState();
        if (state == null)
            throw new StateException("No merge in progress.");
        WorkspaceStorage ws = context.getWorkspace();
        AVLTree<String, TrackedFile> headFiles = context.currentFiles();

        try {
            MyArrayList<TrackedFile> files = headFiles.values();
            for (int i = 0; i < files.size(); i++) {
                TrackedFile f = files.get(i);
                boolean same = ws.isFile(f.getPath())
                        && hasher.hashBlob(ws.readBytes(f.getPath())).equals(f.getHash());
                if (!same)
                    ws.writeBytes(f.getPath(), readFile(f));
            }

            MyArrayList<StagedEntry> staged = repo.getStaging().entries();
            for (int i = 0; i < staged.size(); i++) {
                StagedEntry e = staged.get(i);
                if (e.getType() == ChangeType.ADDED && ws.exists(e.getPath()))
                    ws.deleteFile(e.getPath());
            }
            MyArrayList<String> conflicts = state.getConflicts();
            for (int i = 0; i < conflicts.size(); i++) {
                String p = conflicts.get(i);
                if (!headFiles.search(p) && ws.exists(p))
                    ws.deleteFile(p);
            }

            repo.getStaging().clear();
            context.getStorage().clearStaging();
            repo.setMergeState(null);
            context.getStorage().clearMergeState();
        } catch (VcsException e) {
            context.reload();
            throw e;
        }
        return "Merge aborted. Working Area restored to the last commit of '"
                + repo.getHead().getBranchName() + "'.";
    }

    private byte[] conflictText(TrackedFile ours, TrackedFile theirs) {
        String o = ours == null ? "" : new String(readFile(ours), StandardCharsets.UTF_8);
        String t = theirs == null ? "" : new String(readFile(theirs), StandardCharsets.UTF_8);
        String text = "<<<<<<< ours\n" + endLine(o)
                + "=======\n" + endLine(t)
                + ">>>>>>> theirs\n";
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static String endLine(String s) {
        return s.isEmpty() || s.endsWith("\n") ? s : s + "\n";
    }

    private static boolean hasMarkers(String text) {
        int start = 0;
        while (start <= text.length()) {
            int end = text.indexOf('\n', start);
            if (end < 0)
                end = text.length();
            String line = text.substring(start, end);
            if (line.endsWith("\r"))
                line = line.substring(0, line.length() - 1);
            if (line.startsWith("<<<<<<<") || line.startsWith(">>>>>>>") || line.equals("======="))
                return true;
            start = end + 1;
        }
        return false;
    }

    private byte[] readFile(TrackedFile f) {
        return context.getStorage().readCommitFile(f.getSourceCommitId(), f.getPath());
    }

    private Commit commitOf(String id) {
        Commit c = context.repo().getCommits().get(id);
        if (c == null)
            throw new StorageException("History is broken, missing commit: " + id);
        return c;
    }

    private static boolean same(String a, String b) {
        return Objects.equals(a, b);
    }

    private static String mergeMessage(String source, String target) {
        return "Merge branch '" + source + "' into '" + target + "'";
    }

    private static String utf8(byte[] data) {
        return new String(data, StandardCharsets.UTF_8);
    }
}