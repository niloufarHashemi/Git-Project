package mygit.ServiceLayer;

import mygit.DataStructures.MyArrayList;

public class ListUtil {

    public static String[] toArray(MyArrayList<String> list) {
        String[] result = new String[list.size()];
        for (int i = 0; i < result.length; i++)
            result[i] = list.get(i);
        return result;
    }

    static void sortIgnoreCase(MyArrayList<String> names) {
        for (int i = 1; i < names.size(); i++) {
            String current = names.get(i);
            int j = i - 1;
            while (j >= 0 && names.get(j).compareToIgnoreCase(current) > 0) {
                names.set(j + 1, names.get(j));
                j--;
            }
            names.set(j + 1, current);
        }
    }
}