package mygit.ServiceLayer;

import mygit.Core.Commit;
import mygit.Core.Repository;
import mygit.DataStructures.MyArrayList;
import mygit.DataStructures.MyTrie;

public class PrefixSearchService {

    private final RepositoryContext context;
    private final MyTrie<String> commitTrie;
    private final MyTrie<String> branchTrie;
    private boolean initialized;

    public PrefixSearchService(RepositoryContext context) {
        this.context = context;
        commitTrie = new MyTrie<>();
        branchTrie = new MyTrie<>();
        initialized = false;
    }

    private void initializeIfNeeded() {
        if (initialized)
            return;
        Repository repo = context.repo();
        MyArrayList<Commit> commits = repo.getCommits().values();
        for (int i = 0; i < commits.size(); i++)
            indexCommitInternal(commits.get(i));
        MyArrayList<String> branches = repo.getBranches().names();
        for (int i = 0; i < branches.size(); i++)
            indexBranchInternal(branches.get(i));
        initialized = true;
    }

    public void indexCommit(Commit commit) {
        if (!initialized || commit == null)
            return;
        indexCommitInternal(commit);
    }

    private void indexCommitInternal(Commit commit) {

        String message = commit.getMessage();
        if (message == null || message.trim().isEmpty())
            return;
        String[] words = message.toLowerCase().split("[^\\p{L}\\p{N}_]+");

        for (String x : words) {
            if (!x.isEmpty())
                commitTrie.insert(x, commit.getId());
        }
    }

    public void indexBranch(String branchName) {
        if (!initialized || branchName == null)
            return;
        indexBranchInternal(branchName);
    }

    private void indexBranchInternal(String branchName) {
        branchTrie.insert(branchName.toLowerCase(), branchName);
    }

    public String[] searchBranches(String prefix) {
        initializeIfNeeded();
        MyArrayList<String> matches = branchTrie.searchPrefix(prefix);
        String[] result = new String[matches.size()];
        for (int i = 0; i < matches.size(); i++)
            result[i] = matches.get(i);
        return result;
    }

    public MyArrayList<String> searchCommitIds(String prefix) {
        initializeIfNeeded();
        return commitTrie.searchPrefix(prefix);
    }
}
