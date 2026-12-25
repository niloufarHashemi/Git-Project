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
        RepositoryContext context = new RepositoryContext(storage, files);
        StatusService statusService = new StatusService(context, hasher);

        new ConsoleView(
                new RepositoryService(context),
                new TrackingService(context, hasher),
                statusService,
                new CommitService(context, hasher),
                new HistoryService(context),
                new BranchService(context, statusService),
                files.getRoot().getPath()).run();
    }
}