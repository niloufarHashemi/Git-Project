package mygit.ServiceLayer;

import mygit.Algorithms.Hasher;
import mygit.Core.TrackedFile;
import mygit.DataStructures.MerkleTree;
import mygit.DataStructures.MyArrayList;
import mygit.Exception.InvalidInputException;
import mygit.Storage.WorkspaceStorage;

public class BlockService {

    public static final int DEFAULT_BLOCK_SIZE = 1024;
    private final RepositoryContext context;
    private final Hasher hasher;

    public BlockService(RepositoryContext context, Hasher hasher) {
        this.context = context;
        this.hasher = hasher;
    }

    public String[] blocks(String rawPath, int blockSize) {
        context.repo();
        if (blockSize <= 0)
            throw new InvalidInputException("Block size must be a positive number.");
        WorkspaceStorage ws = context.getWorkspace();
        String path = ws.cleanPath(rawPath);
        if (!ws.isFile(path))
            throw new InvalidInputException("File not found: " + rawPath);

        MerkleTree now = new MerkleTree(ws.readBytes(path), blockSize, hasher);
        TrackedFile committed = context.currentFiles().get(path);
        byte[] oldContent = committed == null ? new byte[0]
                : context.getStorage().readCommitFile(committed.getSourceCommitId(), path);
        MerkleTree old = new MerkleTree(oldContent, blockSize, hasher);

        MyArrayList<String> lines = new MyArrayList<>();
        lines.add("Block size: " + blockSize + " bytes");
        lines.add("Blocks: " + now.blockCount());
        lines.add("Root hash: " + now.rootHash());

        MyArrayList<Integer> changed = now.changedBlocks(old);
        StringBuilder numbers = new StringBuilder();
        for (int i = 0; i < changed.size(); i++)
            numbers.append(' ').append(changed.get(i) + 1);
        lines.add("Changed blocks:" + (changed.isEmpty() ? " none" : numbers));
        if (old.blockCount() > now.blockCount())
            lines.add("Removed blocks: " + (now.blockCount() + 1) + " to " + old.blockCount());
        return ListUtil.toArray(lines);
    }
}