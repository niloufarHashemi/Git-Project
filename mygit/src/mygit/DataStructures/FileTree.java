
package mygit.DataStructures;

public class FileTree {

    private final FileTreeNode root;

    public FileTree(String rootName) {
        root = new FileTreeNode(rootName, true);
    }

    public void addChild(FileTreeNode parent, String name, boolean directory) {
        FileTreeNode child = new FileTreeNode(name, directory);
        parent.addChild(child);
    }

    public String toTreeString() {
        StringBuilder result = new StringBuilder();
        result.append(root.getName()).append("\n");
        for (int i = 0; i < root.getChildrenCount(); i++) {
            FileTreeNode child = root.getChildren().get(i);
            appendNode(result, child, "", i == root.getChildrenCount() - 1);
        }
        return result.toString();
    }

    private void appendNode(StringBuilder result, FileTreeNode node, String prefix, boolean last) {
        result.append(prefix);
        if (last)
            result.append("└── ");
        else
            result.append("├── ");
        result.append(node.getName()).append("\n");
        if (!node.isDirectory())
            return;
        for (int i = 0; i < node.getChildrenCount(); i++) {
            FileTreeNode child = node.getChildren().get(i);
            String newPrefix = prefix;
            if (last)
                newPrefix += "    ";
            else
                newPrefix += "│   ";
            appendNode(result, child, newPrefix, i == node.getChildrenCount() - 1);
        }
    }
    public FileTreeNode getRoot() {
        return root;
    }
}
