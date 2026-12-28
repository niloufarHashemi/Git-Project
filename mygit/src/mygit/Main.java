package mygit;

import mygit.Algorithms.*;
import mygit.ServiceLayer.*;
import mygit.Storage.*;
import mygit.View.ConsoleView;

import java.io.File;

public class Main {
    public static void main(String[] args) {
        String path = args.length > 0 ? args[0] : ".";
        if (!new File(path).isDirectory()) {
            System.out.println("Error: folder not found: " + path);
            return;
        }

        FileManager files = new FileManager(path);
        RepositoryStorage storage = new FileRepositoryStorage(files);
        Hasher hasher = new Sha1Hasher();
        StorageProvider provider = new FileStorageProvider();
        RepositoryContext context = new RepositoryContext(storage, files, files.getRoot().getPath());
        StatusService statusService = new StatusService(context, hasher);
        CommitService commitService = new CommitService(context, hasher);

        new ConsoleView(
                new RepositoryService(context),
                new TrackingService(context, hasher),
                statusService,
                commitService,
                new HistoryService(context),
                new BranchService(context, statusService),
                new MergeService(context, statusService, commitService, hasher),
                new RevertService(context, statusService, commitService),
                new RemoteService(context, statusService, provider),
                new PullRequestService(context, provider),
                files.getRoot().getPath()).run();
    }
}