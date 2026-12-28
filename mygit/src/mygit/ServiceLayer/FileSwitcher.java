package mygit.ServiceLayer;

import mygit.Core.TrackedFile;
import mygit.DataStructures.AVLTree;
import mygit.DataStructures.MyArrayList;
import mygit.Storage.RepositoryStorage;
import mygit.Storage.WorkspaceStorage;

public class FileSwitcher {

    private final RepositoryContext context;

    public FileSwitcher(RepositoryContext context) {
        this.context = context;
    }

    public void switchFiles(AVLTree<String, TrackedFile> from, AVLTree<String, TrackedFile> to) {
        WorkspaceStorage ws = context.getWorkspace();
        RepositoryStorage storage = context.getStorage();

        MyArrayList<String> writePaths = new MyArrayList<>();
        MyArrayList<byte[]> writeData = new MyArrayList<>();
        MyArrayList<TrackedFile> target = to.values();
        for (int i = 0; i < target.size(); i++) {
            TrackedFile t = target.get(i);
            TrackedFile old = from.get(t.getPath());
            if (old != null && old.getHash().equals(t.getHash()))
                continue;
            writePaths.add(t.getPath());
            writeData.add(storage.readCommitFile(t.getSourceCommitId(), t.getPath()));
        }

        MyArrayList<String> oldPaths = from.keys();
        for (int i = 0; i < oldPaths.size(); i++) {
            String p = oldPaths.get(i);
            if (!to.search(p) && ws.exists(p))
                ws.deleteFile(p);
        }

        for (int i = 0; i < writePaths.size(); i++)
            ws.writeBytes(writePaths.get(i), writeData.get(i));
    }
}