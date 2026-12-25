package mygit.View;

public class Command  implements Handler{
    private final String name;
    private final String usage;
    private final String description;
    private final Handler handler;

    Command(String name, String usage, String description, Handler handler) {
        this.name = name;
        this.usage = usage;
        this.description = description;
        this.handler = handler;
    }

    public String getName() {
        return name;
    }

    public String getUsage() {
        return usage;
    }

    public String getDescription() {
        return description;
    }

    public Handler getHandler() {
        return handler;
    }

    @Override
    public void run(String[] args) {
        handler.run(args);
    }
}
