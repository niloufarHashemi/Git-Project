package mygit.ServiceLayer;

import mygit.Algorithms.DiffEngine;
import mygit.Algorithms.Hasher;
import mygit.Core.ChangeType;
import mygit.Core.StagedEntry;
import mygit.Core.TrackedFile;
import mygit.DataStructures.AVLTree;
import mygit.DataStructures.MyArrayList;
import mygit.Exception.InvalidInputException;
import mygit.Storage.WorkspaceStorage;

import java.nio.charset.StandardCharsets;

public class DiffService {

    private final RepositoryContext context;
    private final Hasher hasher;
    private final DiffEngine engine = new DiffEngine();

    public DiffService(RepositoryContext context, Hasher hasher) {
        this.context = context;
        this.hasher = hasher;
    }

    public String[] diff(boolean staged, String rawPrefix) {
        context.repo();
        String prefix = context.getWorkspace().cleanPath(rawPrefix);
        MyArrayList<String> out = new MyArrayList<>();
        boolean matched = staged ? stagedDiff(prefix, out) : workingDiff(prefix, out);
        if (!matched && !prefix.isEmpty() && !context.getWorkspace().exists(prefix)
                && !context.currentFiles().search(prefix))
            throw new InvalidInputException("Path did not match any files: " + rawPrefix);
        if (out.isEmpty())
            out.add("No changes");
        return ListUtil.toArray(out);
    }

    private boolean stagedDiff(String prefix, MyArrayList<String> out) {
        boolean matched = false;
        MyArrayList<StagedEntry> entries = context.repo().getStaging().entries();
        for (int i = 0; i < entries.size(); i++) {
            StagedEntry e = entries.get(i);
            if (!isUnder(e.getPath(), prefix))
                continue;
            matched = true;
            byte[] before = committed(e.getPath());
            byte[] after = e.getType() == ChangeType.DELETED ? null
                    : context.getStorage().readStagedContent(e.getPath());
            print(out, e.getPath(), e.getType(), before, after);
        }
        return matched;
    }

    private boolean workingDiff(String prefix, MyArrayList<String> out) {
        WorkspaceStorage ws = context.getWorkspace();
        AVLTree<String, String> reference = context.trackedHashes();
        AVLTree<String, Boolean> paths = new AVLTree<>();
        MyArrayList<String> tracked = reference.keys();
        for (int i = 0; i < tracked.size(); i++)
            paths.put(tracked.get(i), true);
        MyArrayList<String> onDisk = ws.listFiles("");
        for (int i = 0; i < onDisk.size(); i++)
            paths.put(onDisk.get(i), true);

        boolean matched = false;
        MyArrayList<String> all = paths.keys();
        for (int i = 0; i < all.size(); i++) {
            String p = all.get(i);
            if (!isUnder(p, prefix))
                continue;
            matched = true;
            String oldHash = reference.get(p);
            byte[] after = ws.isFile(p) ? ws.readBytes(p) : null;
            if (oldHash != null && after != null && oldHash.equals(hasher.hashBlob(after)))
                continue;
            byte[] before = null;
            if (oldHash != null) {
                StagedEntry e = context.repo().getStaging().get(p);
                before = e != null ? context.getStorage().readStagedContent(p) : committed(p);
            }
            ChangeType type = oldHash == null ? ChangeType.ADDED
                    : after == null ? ChangeType.DELETED : ChangeType.MODIFIED;
            print(out, p, type, before, after);
        }
        return matched;
    }

    private byte[] committed(String path) {
        TrackedFile f = context.currentFiles().get(path);
        return f == null ? null : context.getStorage().readCommitFile(f.getSourceCommitId(), path);
    }

    private void print(MyArrayList<String> out, String path, ChangeType type, byte[] before, byte[] after) {
        out.add(type + ": " + path);
        if (isBinary(before) || isBinary(after)) {
            out.add("Binary file, no line diff");
            return;
        }
        MyArrayList<String> lines = engine.diff(text(before), text(after));
        for (int i = 0; i < lines.size(); i++)
            out.add(lines.get(i));
    }

    static boolean isBinary(byte[] data) {
        if (data == null)
            return false;
        for (byte x : data) {
            if (x == 0)
                return true;
        }
        return false;
    }

    private static String text(byte[] data) {
        return data == null ? "" : new String(data, StandardCharsets.UTF_8);
    }

    private static boolean isUnder(String path, String prefix) {
        return prefix.isEmpty() || path.equals(prefix) || path.startsWith(prefix + "/");
    }
}
