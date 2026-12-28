package mygit.ServiceLayer;

import mygit.Core.Commit;
import mygit.DataStructures.BST;

public class CommitHistory {

    public static boolean isAncestor(BST<String, Commit> commits, String ancestorId, String tipId) {
        String current = tipId;
        while (current != null) {
            if (current.equals(ancestorId))
                return true;
            Commit c = commits.get(current);
            if (c == null)
                return false;
            current = c.getParentHash();
        }
        return false;
    }
}