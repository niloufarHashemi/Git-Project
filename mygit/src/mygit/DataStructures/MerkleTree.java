package mygit.DataStructures;

import mygit.Algorithms.Hasher;
import mygit.Exception.InvalidIndexException;

import java.nio.charset.StandardCharsets;

public class MerkleTree {

    private final Hasher hasher;
    private final int blockSize;
    private final MyArrayList<MyArrayList<String>> levels = new MyArrayList<>();

    public MerkleTree(byte[] content, int blockSize, Hasher hasher) {
        this.hasher = hasher;
        this.blockSize = blockSize;
        MyArrayList<String> leaves = new MyArrayList<>();
        for (int start = 0; start < content.length; ) {
            int length = Math.min(blockSize, content.length - start);
            byte[] block = new byte[length];
            System.arraycopy(content, start, block, 0, length);
            leaves.add(hasher.hashBlob(block));
            start += length;
        }
        levels.add(leaves);
        MyArrayList<String> current = leaves;
        while (current.size() > 1) {
            MyArrayList<String> parents = new MyArrayList<>();
            for (int i = 0; i < (current.size() + 1) / 2; i++)
                parents.add(combine(current, i));
            levels.add(parents);
            current = parents;
        }
    }

    public int blockCount() {
        return levels.get(0).size();
    }

    public String rootHash() {
        if (blockCount() == 0)
            return hasher.hashBlob(new byte[0]);
        return levels.get(levels.size() - 1).get(0);
    }

    public void update(int index, byte[] block) {
        if (index < 0 || index >= blockCount() || block.length > blockSize)
            throw new InvalidIndexException("Invalid block update: " + index);
        levels.get(0).set(index, hasher.hashBlob(block));
        for (int level = 1; level < levels.size(); level++) {
            index /= 2;
            levels.get(level).set(index, combine(levels.get(level - 1), index));
        }
    }

    public MyArrayList<Integer> changedBlocks(MerkleTree old) {
        MyArrayList<Integer> result = new MyArrayList<>();
        if (blockCount() > 0)
            compare(old, levels.size() - 1, 0, result);
        return result;
    }

    private void compare(MerkleTree old, int level, int index, MyArrayList<Integer> result) {
        if (index >= levels.get(level).size())
            return;
        if (level < old.levels.size() && index < old.levels.get(level).size()
                && levels.get(level).get(index).equals(old.levels.get(level).get(index)))
            return;
        if (level == 0) {
            result.add(index);
            return;
        }
        compare(old, level - 1, 2 * index, result);
        compare(old, level - 1, 2 * index + 1, result);
    }

    private String combine(MyArrayList<String> children, int parent) {
        String text = children.get(2 * parent);
        if (2 * parent + 1 < children.size())
            text += children.get(2 * parent + 1);
        return hasher.hashBlob(text.getBytes(StandardCharsets.UTF_8));
    }
}