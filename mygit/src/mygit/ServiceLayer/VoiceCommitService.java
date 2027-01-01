package mygit.ServiceLayer;

import mygit.Core.ChangeType;
import mygit.Core.StagedEntry;
import mygit.DataStructures.MyArrayList;
import mygit.Integration.VoiceTool;
import mygit.Storage.WorkspaceStorage;

import java.io.File;
import java.nio.charset.StandardCharsets;

public class VoiceCommitService {

    private static final String REQUEST = ".mygit/VOICE_REQUEST.txt";
    private static final int MAX_LINES = 200;

    private final RepositoryContext context;
    private final CommitService commitService;
    private final VoiceTool tool;

    public VoiceCommitService(RepositoryContext context, CommitService commitService, VoiceTool tool) {
        this.context = context;
        this.commitService = commitService;
        this.tool = tool;
    }

    public String commit() {
        commitService.requireCanCommit();      // before opening the browser
        WorkspaceStorage ws = context.getWorkspace();
        ws.writeBytes(REQUEST, describeStaged().getBytes(StandardCharsets.UTF_8));
        try {
            String root = context.getRootPath();
            String message = tool.askMessage(new File(root, REQUEST).getPath(), root);
            if (message == null)
                return "Commit cancelled";
            return commitService.commit(message);
        } finally {
            ws.deleteTree(REQUEST);
        }
    }

    private String describeStaged() {
        StringBuilder text = new StringBuilder();
        MyArrayList<StagedEntry> entries = context.repo().getStaging().entries();   // sorted by path
        for (int i = 0; i < entries.size(); i++) {
            StagedEntry e = entries.get(i);
            text.append(e.getType()).append(' ').append(e.getPath()).append('\n');
            if (e.getType() == ChangeType.DELETED)
                continue;
            byte[] content = context.getStorage().readStagedContent(e.getPath());
            if (DiffService.isBinary(content)) {
                text.append("(binary file)\n");
                continue;
            }
            text.append("--- new content ---\n");
            appendFirstLines(text, new String(content, StandardCharsets.UTF_8));
        }
        return text.toString();
    }

    private void appendFirstLines(StringBuilder text, String content) {
        int start = 0;
        for (int line = 0; line < MAX_LINES && start < content.length(); line++) {
            int end = content.indexOf('\n', start);
            if (end < 0)
                end = content.length();
            text.append(content, start, end).append('\n');
            start = end + 1;
        }
    }
}
