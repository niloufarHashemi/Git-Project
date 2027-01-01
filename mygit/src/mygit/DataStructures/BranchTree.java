package mygit.DataStructures;

import mygit.Exception.InvalidInputException;
import mygit.Exception.VcsException;

public class BranchTree<T extends Identifiable> {
    private final MyHashMap<String, BranchNode<T>> nodes = new MyHashMap<>();
    private final MyArrayList<String> order = new MyArrayList<>();

    public BranchNode<T> addRoot(String name) {
        BranchNode<T> node = new BranchNode<>(name, null, null);
        register(node);
        return node;
    }

    public BranchNode<T> addChild(String name, String parentName, String forkCommitId) {
        BranchNode<T> parent = nodes.get(parentName);
        if (parent == null) {
            throw new InvalidInputException("Parent branch not found: " + parentName);
        }
        BranchNode<T> node = new BranchNode<>(name, parent, forkCommitId);
        register(node);
        parent.getChildren().add(node);
        return node;
    }

    public BranchNode<T> get(String name) { return nodes.get(name); }

    public boolean has(String name) { return nodes.containsKey(name); }

    public MyArrayList<String> names() { return order; }

    public MyArrayList<T> history(String branchName) {
        BranchNode<T> node = nodes.get(branchName);
        if (node == null)
            throw new InvalidInputException("Branch not found: " + branchName);

        MyArrayList<T> result = new MyArrayList<>();
        node.getCommits().Backward();
        while (true) {
            try {
                result.add(node.getCommits().traverseBackward());
            }
            catch (VcsException e) {
                break;
            }
        }
        String fork = node.getForkCommitId();
        BranchNode<T> owner = node.getParent();
        while (fork != null && owner != null) {
            int index = indexOfCommit(owner, fork);
            if (index < 0) {
                owner = owner.getParent();
                continue;
            }
            for (int i = index; i >= 0; i--)
                result.add(owner.getCommits().get(i));

            fork = owner.getForkCommitId();
            owner = owner.getParent();
        }
        return result;
    }

    private void register(BranchNode<T> node) {
        if (nodes.containsKey(node.getName())) {
            throw new InvalidInputException("Branch already exists: " + node.getName());
        }
        nodes.put(node.getName(), node);
        order.add(node.getName());
    }

    private int indexOfCommit(BranchNode<T> branch, String commitId) {
        for (int i = 0; i < branch.getCommits().size(); i++) {
            if (branch.getCommits().get(i).getId().equals(commitId)) {
                return i;
            }
        }
        return -1;
    }

    public MyArrayList<String> treeLines(String activeName) {
        MyArrayList<String> lines = new MyArrayList<>();
        for (int i = 0; i < order.size(); i++) {
            BranchNode<T> node = nodes.get(order.get(i));
            if (node.getParent() == null) {
                lines.add(label(node, activeName));
                appendChildren(lines, node, "", activeName);
            }
        }
        return lines;
    }

    private void appendChildren(MyArrayList<String> lines, BranchNode<T> parent, String prefix, String activeName) {
        MyArrayList<BranchNode<T>> children = parent.getChildren();
        for (int i = 0; i < children.size(); i++) {
            BranchNode<T> child = children.get(i);
            boolean last = i == children.size() - 1;
            lines.add(prefix + (last ? "└── " : "├── ") + label(child, activeName));
            appendChildren(lines, child, prefix + (last ? "    " : "│   "), activeName);
        }
    }

    private String label(BranchNode<T> node, String activeName) {
        String text = node.getName();
        if (node.getName().equals(activeName))
            text += " *";
        String fork = node.getForkCommitId();
        if (node.getParent() != null && fork != null)
            text += "  (from " + (fork.length() > 7 ? fork.substring(0, 7) : fork) + ")";
        return text;
    }
}