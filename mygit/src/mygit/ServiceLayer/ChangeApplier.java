package mygit.ServiceLayer;

import mygit.Core.ChangeType;
import mygit.Core.StagedEntry;
import mygit.Core.StagingArea;
import mygit.Core.TrackedFile;
import mygit.Storage.RepositoryStorage;
import mygit.Storage.WorkspaceStorage;

public class ChangeApplier {

    private final RepositoryContext context;

    public ChangeApplier(RepositoryContext context) {
        this.context = context;
    }

    public void apply(String path, String hash, byte[] data) {
        WorkspaceStorage ws = context.getWorkspace();
        RepositoryStorage storage = context.getStorage();
        StagingArea staging = context.repo().getStaging();
        TrackedFile inHead = context.currentFiles().get(path);

        if (hash == null) {
            if (ws.exists(path))
                ws.deleteFile(path);
            if (inHead != null) {
                staging.stage(new StagedEntry(path, ChangeType.DELETED, null));
                storage.deleteStagedContent(path);
            }
            else if (staging.unstage(path))
                storage.deleteStagedContent(path);
            return;
        }
        ws.writeBytes(path, data);
        if (inHead != null && inHead.getHash().equals(hash)) {
            if (staging.unstage(path))
                storage.deleteStagedContent(path);
        }
        else {
            staging.stage(new StagedEntry(path,
                    inHead == null ? ChangeType.ADDED : ChangeType.MODIFIED, hash));
            storage.writeStagedContent(path, data);
        }
    }
}