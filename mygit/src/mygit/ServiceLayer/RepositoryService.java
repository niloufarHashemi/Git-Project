package mygit.ServiceLayer;

import mygit.Core.*;
import mygit.Exception.*;

public class RepositoryService {

    private static RepositoryService repositoryService;
    public static RepositoryService getGameSettingInstance(RepositoryContext context) {
        if (repositoryService == null){
            repositoryService = new RepositoryService(context);
        }
        return repositoryService;
    }

    private final RepositoryContext context;

    public RepositoryService(RepositoryContext context) {
        this.context = context;
    }

    public void init() {
        if (context.getStorage().exists())
            throw new RepositoryException("Repository already initialized in this folder.");
        context.getStorage().create();
        context.reload();
    }

    public String register(String name, String email) {
        Repository repo = context.repo();
        String cleanName = name.trim();
        if (cleanName.isEmpty())
            throw new InvalidInputException("Name must not be empty.");
        if (!isValidEmail(email))
            throw new InvalidInputException("Invalid email (must look like name@domain): " + email);
        Config config = repo.getConfig();
        config.setUser(cleanName, email);
        context.getStorage().saveConfig(config);
        return cleanName + " <" + email + ">";
    }

    private static boolean isValidEmail(String email) {
        int at = -1;
        for (int i = 0; i < email.length(); i++) {
            char c = email.charAt(i);
            if (c == ' ' || c == '\t')
                return false;
            if (c == '@') {
                if (at >= 0)
                    return false;
                at = i;
            }
        }
        return at > 0 && at < email.length() - 1;
    }

    public String rootPath() {
        return context.getRootPath();
    }
}