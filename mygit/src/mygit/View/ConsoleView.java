package mygit.View;

import mygit.Exception.*;
import mygit.ServiceLayer.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class ConsoleView {

    private final RepositoryService repositoryService;
    private final CommandParser commandParser;
    private final TrackingService trackingService;
    private final CommitService commitService;
    private final HistoryService historyService;
    private final BranchService branchService;
    private final MergeService mergeService;
    private final RevertService revertService;
    private final RemoteService remoteService;
    private final PullRequestService pullRequestService;
    private final ResetService resetService;
    private final FileTreeService fileTreeService;
    private final FileConsoleService files;
    private final BlockService blockService;
    private final DiffService diffService;
    private final VoiceCommitService voiceCommitService;
    private final String rootPath;
    private final Command[] fileCommands;
    private final Command[] commands;
    private boolean running = true;

    public ConsoleView(RepositoryService repositoryService, TrackingService trackingService,
                       StatusService statusService, CommitService commitService,
                       HistoryService historyService, BranchService branchService,
                       MergeService mergeService, RevertService revertService, ResetService resetService,
                       RemoteService remoteService, PullRequestService pullRequestService,
                       FileTreeService fileTreeService, FileConsoleService files,
                       BlockService blockService, DiffService diffService,
                       VoiceCommitService voiceCommitService, String rootPath) {
        this.voiceCommitService = voiceCommitService;
        this.diffService = diffService;
        this.blockService = blockService;
        this.files = files;
        this.repositoryService = repositoryService;
        this.commandParser = new CommandParser();
        this.commitService = commitService;
        this.trackingService = trackingService;
        this.historyService = historyService;
        this.branchService = branchService;
        this.mergeService = mergeService;
        this.revertService = revertService;
        this.rootPath = rootPath;
        this.remoteService = remoteService;
        this.pullRequestService = pullRequestService;
        this.resetService = resetService;
        this.fileTreeService = fileTreeService;
        this.fileCommands = createFileCommands();
        Handler pullRequestHandler = args -> {
            String usage = "Usage: git pull-request <source> <target> -m \"<title>\" | -list | -reject <id> | -accept <id>";
            if (args.length == 1 && isOption(args[0], "list")) {
                String[] lines = pullRequestService.list();
                if (lines.length == 0)
                    System.out.println("No pull requests");
                for (int i = 0; i < lines.length; i++)
                    System.out.println(lines[i]);
            } else if (args.length == 2 && isOption(args[0], "reject")) {
                System.out.println(pullRequestService.reject(args[1]));
            } else if (args.length == 2 && isOption(args[0], "accept")) {
                System.out.println(pullRequestService.accept(args[1]));
            } else if (args.length == 4 && args[2].equals("-m") && !args[0].startsWith("-")) {
                System.out.println(pullRequestService.create(args[0], args[1], args[3]));
            } else {
                throw new InvalidInputException(usage);
            }
        };
        this.commands = new Command[] {
                new Command("init", "git init", "Create an empty repository",
                        args -> {
                            requireArgs(args, 0, "git init");
                            repositoryService.init();
                            System.out.println("Initialized empty repository in " + repositoryService.rootPath() + "/.mygit");
                        }),
                new Command("register", "git register <name> <email>", "Set the commit author",
                        args -> {
                            requireArgs(args, 2, "git register <name> <email>");
                            String author = repositoryService.register(args[0], args[1]);
                            System.out.println("Author set to " + author);
                        }),
                new Command("add", "git add <path | .>", "Stage changes",
                        args -> {
                            requireArgs(args, 1, "git add <path | .>");
                            trackingService.add(files.toRootPath(args[0]));
                        }),
                new Command("rm", "git rm <file_path>", "Delete a file and stage the deletion",
                        args -> {
                            requireArgs(args, 1, "git rm <file_path>");
                            System.out.println("rm '" + trackingService.remove(files.toRootPath(args[0])) + "'");
                        }),
                new Command("ls-files", "git ls-files", "List tracked files",
                        args -> {
                            requireArgs(args, 0, "git ls-files");
                            String[] list = trackingService.listTrackedFiles();
                            for (int i = 0; i < list.length; i++) {
                                System.out.println(list[i]);
                            }
                        }),
                new Command("status", "git status", "Show the state of your files",
                        args -> {
                            requireArgs(args, 0, "git status");
                            printStatus(statusService.status());
                        }),
                new Command("commit", "git commit -m \"<message>\" | --voice", "Save a snapshot of staged changes",
                        args -> {
                            if (args.length == 1 && args[0].equals("--voice")) {
                                System.out.println(voiceCommitService.commit());
                                return;
                            }
                            if (args.length != 2 || !args[0].equals("-m")) {
                                throw new InvalidInputException("Usage: git commit -m \"<message>\"");
                            }
                            System.out.println(commitService.commit(args[1]));
                        }),
                new Command("restore", "git restore [--staged] <file_path>", "Discard local changes or unstage",
                        args -> {
                            String usage = "Usage: git restore [--staged] <file_path>";
                            if (args.length == 1 && !args[0].startsWith("-")) {
                                System.out.println("Restored " + trackingService.restoreWorking(files.toRootPath(args[0])));
                            } else if (args.length == 2 && (args[0].equals("--staged") || args[0].equals("-staged"))) {
                                System.out.println("Unstaged " + trackingService.restoreStaged(files.toRootPath(args[1])));
                            } else {
                                throw new InvalidInputException(usage);
                            }
                        }),
                new Command("blocks", "git blocks <path> [<size>]", "Compare file blocks with the last commit",
                        args -> {
                            if (args.length != 1 && args.length != 2)
                                throw new InvalidInputException("Usage: git blocks <path> [<size>]");
                            int size = BlockService.DEFAULT_BLOCK_SIZE;
                            if (args.length == 2) {
                                try {
                                    size = Integer.parseInt(args[1]);
                                } catch (NumberFormatException e) {
                                    throw new InvalidInputException("Invalid block size: " + args[1]);
                                }
                            }
                            for (String x : blockService.blocks(files.toRootPath(args[0]), size))
                                System.out.println(x);
                        }),
                new Command("diff", "git diff [--staged] [<path>]", "Show line-by-line changes",
                        args -> {
                            boolean staged = args.length > 0 && isOption(args[0], "staged");
                            int next = staged ? 1 : 0;
                            if (args.length > next + 1 || (args.length == next + 1 && args[next].startsWith("-")))
                                throw new InvalidInputException("Usage: git diff [--staged] [<path>]");
                            String path = args.length == next ? "" : files.toRootPath(args[next]);
                            for (String x : diffService.diff(staged, path))
                                System.out.println(x);
                        }),
                new Command("log", "git log", "Show the commit history",
                        args -> {
                            requireArgs(args, 0, "git log");
                            CommitInfo[] list = historyService.log();
                            if (list.length == 0) {
                                System.out.println("No commits yet");
                                return;
                            }
                            for (int i = 0; i < list.length; i++) {
                                System.out.println("commit " + list[i].shortId + " " + list[i].author + " " + list[i].time);
                                System.out.println(" " + list[i].message);
                            }
                        }),
                new Command("show", "git show <commit_id>", "Show one commit in detail",
                        args -> {
                            requireArgs(args, 1, "git show <commit_id>");
                            CommitInfo c = historyService.show(args[0]);
                            System.out.println("commit " + c.id);
                            System.out.println("Author: " + c.author);
                            System.out.println("Date:   " + c.time);
                            System.out.println();
                            System.out.println("    " + c.message);
                            System.out.println();
                            if (c.changes.length == 0) {
                                System.out.println("No file changes");
                            } else {
                                System.out.println("Changed files:");
                                for (int i = 0; i < c.changes.length; i++) {
                                    System.out.println("  " + c.changes[i]);
                                }
                            }
                        }),
                new Command("search", "git search \"<keyword>\" | git search --prefix \"<prefix>\"", "Search commit messages or search by prefix",
                        args -> {
                            if (args.length == 1) {
                                SearchHit[] hits = historyService.search(args[0]);
                                if (hits.length == 0) {
                                    System.out.println("No commit matches");
                                    return;
                                }
                                for (SearchHit x : hits)
                                    System.out.println(x.shortId + " (score " + x.score + ") " + x.time + "  " + x.message);
                                return;
                            }
                            if (args.length == 2 && args[0].equals("--prefix")) {
                                String prefix = args[1];
                                String[] branches = historyService.searchBranchesByPrefix(prefix);
                                SearchHit[] hits = historyService.searchPrefix(prefix);
                                System.out.println("Branches:");
                                if (branches.length == 0)
                                    System.out.println("  No matching branches");
                                else {
                                    for (String x : branches)
                                        System.out.println("  " + x);
                                }
                                System.out.println();
                                System.out.println("Commits:");
                                if (hits.length == 0)
                                    System.out.println("  No matching commits");
                                else {
                                    for (SearchHit x : hits)
                                        System.out.println("  " + x.shortId + "  " + x.time + "  " + x.message);
                                }
                                return;
                            }
                            throw new InvalidInputException("Usage: git search \"<keyword>\" | git search --prefix \"<prefix>\"");
                        }),
                new Command("branch", "git branch [<branch_name>]", "List branches or create one",
                        args -> {
                            if (args.length == 0) {
                                String[] lines = branchService.listBranches();
                                for (int i = 0; i < lines.length; i++) {
                                    System.out.println(lines[i]);
                                }
                            } else if (args.length == 1) {
                                System.out.println("Created branch '" + branchService.createBranch(args[0]) + "'");
                            } else {
                                throw new InvalidInputException("Usage: git branch [<branch_name>]");
                            }
                        }),
                new Command("checkout", "git checkout <branch_name | commit_id>", "Switch branch or commit",
                        args -> {
                            requireArgs(args, 1, "git checkout <branch_name | commit_id>");
                            System.out.println(branchService.checkout(args[0]));
                        }),
                new Command("merge", "git merge <source_branch> | --abort", "Merge a branch into the current one",
                        args -> {
                            if (args.length == 1 && (args[0].equals("--abort") || args[0].equals("-abort"))) {
                                System.out.println(mergeService.abort());
                            } else if (args.length == 1 && !args[0].startsWith("-")) {
                                System.out.println(mergeService.merge(args[0]));
                            } else {
                                throw new InvalidInputException("Usage: git merge <source_branch> | git merge --abort");
                            }
                        }),
                new Command("conflict", "git conflict resolve <file> -use <ours|theirs|manual>",
                        "Resolve a conflict during a merge",
                        args -> {
                            boolean ok = args.length == 4 && args[0].equals("resolve")
                                    && (args[2].equals("-use") || args[2].equals("--use"));
                            if (!ok) {
                                throw new InvalidInputException(
                                        "Usage: git conflict resolve <file_path> -use <ours|theirs|manual>");
                            }
                            System.out.println(mergeService.resolve(files.toRootPath(args[1]), args[3]));
                        }),
                new Command("revert", "git revert <commit_id>", "Undo a commit with a new commit",
                        args -> {
                            requireArgs(args, 1, "git revert <commit_id>");
                            System.out.println(revertService.revert(args[0]));
                        }),
                new Command(
                        "reset", "git reset [--soft|--mixed|--hard] <commit_id> | --undo", "Move branch HEAD to an earlier commit or undo reset",
                        args -> {
                            if (args.length == 1 && isOption(args[0], "undo")) {
                                System.out.println(resetService.undo(true));
                                return;
                            }
                            String mode = "mixed";
                            String commitId;
                            if (args.length == 1)
                                commitId = args[0];
                            else if (args.length == 2) {
                                if (isOption(args[0], "soft"))
                                    mode = "soft";
                                else if (isOption(args[0], "mixed"))
                                    mode = "mixed";
                                else if (isOption(args[0], "hard"))
                                    mode = "hard";
                                else
                                    throw new InvalidInputException("Usage: git reset [--soft|--mixed|--hard] <commit_id> | git reset --undo");
                                commitId = args[1];
                            }
                            else
                                throw new InvalidInputException("Usage: git reset [--soft|--mixed|--hard] <commit_id> | git reset --undo");
                            boolean confirmed = mode.equals("hard");
                            System.out.println(resetService.reset(commitId, mode, confirmed));
                        }),
                new Command("remote", "git remote [<remote_path>]", "Show or set the remote folder",
                        args -> {
                            if (args.length == 0) {
                                String current = remoteService.currentRemote();
                                System.out.println(current == null ? "No remote is set" : current);
                            } else if (args.length == 1) {
                                System.out.println("Remote set to " + remoteService.setRemote(files.toExternalPath(args[0])));
                            } else {
                                throw new InvalidInputException("Usage: git remote [<remote_path>]");
                            }
                        }),
                new Command("clone", "git clone <remote_path> <local_path>", "Copy a repository into a new folder",
                        args -> {
                            requireArgs(args, 2, "git clone <remote_path> <local_path>");
                            System.out.println(remoteService.cloneRepository(
                                    files.toExternalPath(args[0]), files.toExternalPath(args[1])));
                        }),
                new Command("push", "git push <branch_name>", "Send a branch to the remote",
                        args -> {
                            requireArgs(args, 1, "git push <branch_name>");
                            System.out.println(remoteService.push(args[0]));
                        }),
                new Command("pull", "git pull <branch_name>", "Get a branch from the remote",
                        args -> {
                            requireArgs(args, 1, "git pull <branch_name>");
                            System.out.println(remoteService.pull(args[0]));
                        }),
                new Command("pull-request", "git pull-request <src> <target> -m \"<title>\" | -list | -reject <id> | -accept <id>",
                        "Manage merge requests on the remote", pullRequestHandler),
                new Command("request-pull", "git request-pull -accept <id>",
                        "Same as pull-request (accept form used in the project text)", pullRequestHandler)
        };
    }

    private void printStatus(StatusReport r) {
        System.out.println(r.branchLine);
        if (r.mergeLine != null) {
            System.out.println(r.mergeLine);
        }
        if (r.isClean()) {
            System.out.println("Nothing to commit, working tree clean");
            return;
        }
        printSection("Staged:", r.staged);
        printSection("Modified:", r.modified);
        printSection("Deleted:", r.deleted);
        printSection("Untracked:", r.untracked);
    }

    private void printSection(String title, String[] lines) {
        if (lines.length == 0)
            return;
        System.out.println(title);
        for (String x : lines)
            System.out.println("  " + x);

    }

    public void run() {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        System.out.println("mygit ready in " + rootPath + ". Type \"help\" for commands.");
        while (running) {
            System.out.print("/" + files.currentDirectory() + "> ");
            System.out.flush();
            String line;
            try {
                line = in.readLine();
            } catch (IOException e) {
                System.out.println("Error: cannot read input");
                break;
            }
            if (line == null)
                break;
            handleLine(line);
        }
    }

    private void handleLine(String line) {
        try {
            String[] tokens = commandParser.parse(line);
            if (tokens.length == 0)
                return;
            String first = tokens[0];
            if (first.equals("exit")) {
                running = false;
                return;
            }
            if (first.equals("help")) {
                printHelp();
                return;
            }
            Command fileCommand = find(fileCommands, first);
            if (fileCommand != null) {
                fileCommand.run(slice(tokens, 1));
                return;
            }
            if (!first.equals("git"))
                throw new InvalidInputException("Unknown command: " + first + ". Type \"help\".");
            if (tokens.length < 2)
                throw new InvalidInputException("Usage: git <command>. Type \"help\".");
            Command command = find(commands, tokens[1]);
            if (command == null)
                throw new InvalidInputException("Unknown git command: " + tokens[1] + ". Type \"help\".");
            command.run(slice(tokens, 2));
        } catch (VcsException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("Unexpected error: " + e.getMessage());
        }
    }

    private Command find(Command[] list, String name) {
        for (Command x : list) {
            if (x.getName().equals(name))
                return x;
        }
        return null;
    }

    private static String[] slice(String[] all, int from) {
        String[] part = new String[all.length - from];
        for (int i = from; i < all.length; i++) {
            part[i - from] = all[i];
        }
        return part;
    }

    private static void requireArgs(String[] args, int expected, String usage) {
        if (args.length != expected)
            throw new InvalidInputException("Usage: " + usage);
    }

    private static boolean isOption(String arg, String name) {
        return arg.equals("-" + name) || arg.equals("--" + name);
    }

    private Command[] createFileCommands() {
        return new Command[] {
                new Command("touch", "touch <file>", "Create an empty file", args -> {
                    requireArgs(args, 1, "touch <file>");
                    files.touch(args[0]);
                }),
                new Command("write", "write [-a] <file> \"<text>\"", "Write or append text", args -> {
                    boolean append = args.length == 3 && args[0].equals("-a");
                    if (!append && args.length != 2)
                        throw new InvalidInputException("Usage: write [-a] <file> \"<text>\"");
                    int start = append ? 1 : 0;
                    files.write(args[start], args[start + 1], append);
                }),
                new Command("cat", "cat <file>", "Show a file", args -> {
                    requireArgs(args, 1, "cat <file>");
                    String content = files.read(args[0]);
                    System.out.print(content);
                    if (!content.isEmpty() && !content.endsWith("\n"))
                        System.out.println();
                }),
                new Command("mkdir", "mkdir <dir>", "Create a folder", args -> {
                    requireArgs(args, 1, "mkdir <dir>");
                    files.makeDirectory(args[0]);
                }),
                new Command("cd", "cd <dir | .. | />", "Change folder", args -> {
                    requireArgs(args, 1, "cd <dir>");
                    files.changeDirectory(args[0]);
                }),
                new Command("ls", "ls [<dir>]", "List a folder", args -> {
                    if (args.length > 1)
                        throw new InvalidInputException("Usage: ls [<dir>]");
                    for (String x : files.list(args.length == 0 ? null : args[0]))
                        System.out.println(x);
                }),
                new Command("rm", "rm [-r] <path>", "Delete a file or folder", args -> {
                    boolean recursive = args.length == 2 && args[0].equals("-r");
                    if (!recursive && args.length != 1)
                        throw new InvalidInputException("Usage: rm <file> | rm -r <dir>");
                    files.remove(args[recursive ? 1 : 0], recursive);
                }),
                new Command("tree", "tree [<dir>]", "Show the folder tree", args -> {
                    if (args.length > 1)
                        throw new InvalidInputException("Usage: tree [<dir>]");
                    String path = args.length == 0 ? files.currentDirectory() : files.toRootPath(args[0]);
                    System.out.print(fileTreeService.build(path).toTreeString());
                })
        };
    }

    private void printUsages(Command[] list) {
        for (Command x : list) {
            StringBuilder line = new StringBuilder("  " + x.getUsage() + " ");
            while (line.length() < 36) {
                line.append(' ');
            }
            System.out.println(line + x.getDescription());
        }
    }

    private void printHelp() {
        System.out.println("Commands:");
        printUsages(commands);
        printUsages(fileCommands);
        System.out.println("  help                              Show this list");
        System.out.println("  exit                              Quit");
    }
}