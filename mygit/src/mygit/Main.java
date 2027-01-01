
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
        PrefixSearchService prefixSearchService = new PrefixSearchService(context);
        CommitService commitService = new CommitService(context, hasher, prefixSearchService);
        RepositoryService repositoryService = new RepositoryService(context);
        TrackingService trackingService = new TrackingService(context, hasher);
        HistoryService historyService = new HistoryService(context, prefixSearchService);
        BranchService branchService = new BranchService(context, statusService, prefixSearchService);
        MergeService mergeService = new MergeService(context, statusService, commitService, hasher);
        RevertService revertService = new RevertService(context, statusService, commitService);
        ResetService resetService = new ResetService(context);
        RemoteService remoteService = new RemoteService(context, statusService, provider);
        PullRequestService pullRequestService = new PullRequestService(context, provider);
        VoiceCommitService voiceCommitService = new VoiceCommitService(context, commitService,
                new mygit.Integration.VoiceTool());
        DiffService diffService = new DiffService(context, hasher);
        BlockService blockService = new BlockService(context, hasher);
        FileTreeService fileTreeService = new FileTreeService(context);
        FileConsoleService fileConsoleService = new FileConsoleService(context);
        ConsoleView consoleView = new ConsoleView(repositoryService, trackingService, statusService,
                commitService, historyService, branchService, mergeService, revertService, resetService,
                remoteService, pullRequestService, fileTreeService, fileConsoleService, blockService, diffService, voiceCommitService, files.getRoot().getPath());

        consoleView.run();
    }
}
