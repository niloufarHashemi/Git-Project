package mygit.ServiceLayer;

import mygit.DataStructures.MyArrayList;
import mygit.DataStructures.MyStack;
import mygit.Exception.InvalidInputException;
import mygit.Storage.WorkspaceStorage;

import java.io.File;
import java.nio.charset.StandardCharsets;

public class FileConsoleService {

    private final RepositoryContext context;
    private WorkspaceStorage lastWorkspace;
    private String current = "";   // "" = root

    public FileConsoleService(RepositoryContext context) {
        this.context = context;
    }

    public String currentDirectory() {
        WorkspaceStorage ws = context.getWorkspace();
        if (ws != lastWorkspace) {
            lastWorkspace = ws;
            current = "";
        }
        while (!current.isEmpty() && !ws.isDirectory(current))
            current = parentOf(current);
        return current;
    }

    public String toRootPath(String input) {
        String text = input.replace('\\', '/');
        MyStack<String> stack = new MyStack<>();
        if (!text.startsWith("/"))
            pushParts(stack, currentDirectory(), input);
        pushParts(stack, text, input);
        StringBuilder path = new StringBuilder();
        for (int i = 0; i < stack.size(); i++) {
            if (i > 0)
                path.append('/');
            path.append(stack.getFromBottom(i));
        }
        return context.getWorkspace().cleanPath(path.toString());
    }

    public String toExternalPath(String input) {
        String dir = currentDirectory();
        if (dir.isEmpty() || new File(input).isAbsolute())
            return input;
        return dir + "/" + input;
    }

    public void changeDirectory(String input) {
        String path = toRootPath(input);
        if (!context.getWorkspace().isDirectory(path))
            throw new InvalidInputException("Not a directory: " + input);
        current = realName(path);
    }

    public void touch(String input) {
        String path = requireWritable(input);
        if (!context.getWorkspace().exists(path))
            context.getWorkspace().writeBytes(path, new byte[0]);
    }

    public void write(String input, String text, boolean append) {
        WorkspaceStorage ws = context.getWorkspace();
        String path = requireWritable(input);
        byte[] added = text.replace("\\n", "\n").getBytes(StandardCharsets.UTF_8);
        if (append && ws.exists(path)) {
            byte[] old = ws.readBytes(path);
            byte[] all = new byte[old.length + added.length];
            System.arraycopy(old, 0, all, 0, old.length);
            System.arraycopy(added, 0, all, old.length, added.length);
            added = all;
        }
        ws.writeBytes(path, added);
    }

    public String read(String input) {
        String path = toRootPath(input);
        if (!context.getWorkspace().isFile(path))
            throw new InvalidInputException("File not found: " + input);
        return new String(context.getWorkspace().readBytes(path), StandardCharsets.UTF_8);
    }

    public void makeDirectory(String input) {
        String path = toRootPath(input);
        if (context.getWorkspace().exists(path))
            throw new InvalidInputException("Already exists: " + input);
        requireParent(path, input);
        context.getWorkspace().makeDirectory(path);
    }

    public String[] list(String input) {
        WorkspaceStorage ws = context.getWorkspace();
        String path = input == null ? currentDirectory() : toRootPath(input);
        if (!ws.exists(path))
            throw new InvalidInputException("Path does not exist: " + input);
        if (ws.isFile(path))
            return new String[] { path.substring(path.lastIndexOf('/') + 1) };
        MyArrayList<String> names = ws.listChildren(path);
        ListUtil.sortIgnoreCase(names);
        MyArrayList<String> lines = new MyArrayList<>();
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            if (name.equalsIgnoreCase(".mygit"))
                continue;
            String child = path.isEmpty() ? name : path + "/" + name;
            lines.add(ws.isDirectory(child) ? name + "/" : name);
        }
        return ListUtil.toArray(lines);
    }

    public void remove(String input, boolean recursive) {
        WorkspaceStorage ws = context.getWorkspace();
        String path = toRootPath(input);
        if (path.isEmpty())
            throw new InvalidInputException("Cannot remove the root folder");
        if (!ws.exists(path))
            throw new InvalidInputException("Path does not exist: " + input);
        if (ws.isDirectory(path)) {
            if (!recursive)
                throw new InvalidInputException(input + " is a directory. Use: rm -r <dir>");
            String dir = currentDirectory();
            if (dir.equals(path) || dir.startsWith(path + "/"))
                throw new InvalidInputException("Cannot remove the folder you are in");
        }
        else if (recursive)
            throw new InvalidInputException(input + " is a file. Use: rm <file>");
        ws.deleteTree(path);
    }

    private String requireWritable(String input) {
        String path = toRootPath(input);
        if (path.isEmpty() || context.getWorkspace().isDirectory(path))
            throw new InvalidInputException("Not a file: " + input);
        requireParent(path, input);
        return path;
    }

    private void requireParent(String path, String input) {
        if (!context.getWorkspace().isDirectory(parentOf(path)))
            throw new InvalidInputException("Parent folder does not exist: " + input);
    }

    private void pushParts(MyStack<String> stack, String path, String original) {
        for (String part : path.split("/")) {
            if (part.isEmpty() || part.equals("."))
                continue;
            if (part.equals("..")) {
                if (stack.isEmpty())
                    throw new InvalidInputException("Path escapes the project: " + original);
                stack.pop();
            }
            else if (part.equalsIgnoreCase(".mygit"))
                throw new InvalidInputException("The .mygit folder cannot be used: " + original);
            else
                stack.push(part);
        }
    }

    private String realName(String path) {
        String result = "";
        for (String part : path.split("/")) {
            MyArrayList<String> names = context.getWorkspace().listChildren(result);
            String match = part;
            for (int i = 0; i < names.size(); i++) {
                if (names.get(i).equals(part)) {
                    match = part;
                    break;
                }
                if (names.get(i).equalsIgnoreCase(part))
                    match = names.get(i);
            }
            result = result.isEmpty() ? match : result + "/" + match;
        }
        return result;
    }

    private static String parentOf(String path) {
        int index = path.lastIndexOf('/');
        return index < 0 ? "" : path.substring(0, index);
    }
}