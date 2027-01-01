package mygit.DataStructures;

public class FileTreeNode {

    private final String name;
    private final boolean directory;
    private FileTreeNode parent;
    private final MyArrayList<FileTreeNode> children;

    public FileTreeNode(String name, boolean directory) {
        this.name = name;
        this.directory = directory;
        this.parent = null;
        this.children = new MyArrayList<>();
    }

    public void addChild(FileTreeNode child) {
        if (!this.directory)
            throw new IllegalStateException("Cannot add child to a file: " + name);
        if (child == null)
            throw new IllegalArgumentException("Child cannot be null");
        child.parent = this;
        children.add(child);
    }

    public int getChildrenCount() {
        return children.size();
    }
    public String getName() {
        return name;
    }
    public boolean isDirectory() {
        return directory;
    }
    public FileTreeNode getParent() {
        return parent;
    }
    public MyArrayList<FileTreeNode> getChildren() {
        return children;
    }
}
