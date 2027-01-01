package mygit.ServiceLayer;

import mygit.DataStructures.FileTree;
import mygit.DataStructures.FileTreeNode;
import mygit.DataStructures.MyArrayList;
import mygit.Exception.InvalidInputException;
import mygit.Storage.WorkspaceStorage;

public class FileTreeService {

    private final RepositoryContext context;

    public FileTreeService(RepositoryContext context) {
        this.context = context;
    }

    public FileTree build(String relativePath) {
        if (relativePath == null)
            relativePath = "";
        WorkspaceStorage ws = context.getWorkspace();
        relativePath = ws.cleanPath(relativePath);
        if (!ws.exists(relativePath))
            throw new InvalidInputException("Path does not exist: " + relativePath);
        if (!ws.isDirectory(relativePath))
            throw new InvalidInputException("Path is not a directory: " + relativePath);
        String rootName = relativePath.isEmpty() ? "."
                : relativePath.substring(relativePath.lastIndexOf('/') + 1);
        FileTree tree = new FileTree(rootName);
        buildChildren(tree.getRoot(), relativePath);
        return tree;
    }

    private void buildChildren(FileTreeNode parent, String parentPath) {
        WorkspaceStorage ws = context.getWorkspace();
        MyArrayList<String> children = ws.listChildren(parentPath);
        ListUtil.sortIgnoreCase(children);
        for (int i = 0; i < children.size(); i++) {
            String name = children.get(i);
            if (name.equalsIgnoreCase(".mygit"))
                continue;
            String path = parentPath.isEmpty() ? name : parentPath + "/" + name;
            boolean directory = ws.isDirectory(path);
            FileTreeNode child = new FileTreeNode(name, directory);
            parent.addChild(child);
            if (directory)
                buildChildren(child, path);
        }
    }
}