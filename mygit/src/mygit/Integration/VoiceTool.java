package mygit.Integration;

import mygit.Exception.RemoteException;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class VoiceTool {

    // Returns the confirmed message, or null if the user cancelled
    public String askMessage(String requestFile, String workingDirectory) {
        String tool = System.getenv("MYGIT_VOICE");
        if (tool == null || tool.isBlank() || !new File(tool).isFile())
            throw new RemoteException("Set MYGIT_VOICE to the full path of mygit-voice.py");

        boolean windows = System.getProperty("os.name").toLowerCase().startsWith("windows");
        ProcessBuilder builder = new ProcessBuilder(windows ? "python" : "python3", tool, requestFile);
        builder.directory(new File(workingDirectory));
        builder.environment().put("PYTHONIOENCODING", "utf-8");   // Persian text on Windows
        builder.redirectError(ProcessBuilder.Redirect.INHERIT);    // tool errors go to the console

        try {
            Process process = builder.start();
            String output;
            int code;
            try {
                output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
                code = process.waitFor();
            } finally {
                process.destroy();
            }
            if (code == 1)
                return null;
            if (code != 0)
                throw new RemoteException("Voice tool failed (exit code " + code
                        + "). You can use: git commit -m \"<message>\"");
            return output;
        } catch (IOException e) {
            throw new RemoteException("Cannot run Python. Is it installed and in PATH?");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RemoteException("Voice commit was interrupted.");
        }
    }
}
