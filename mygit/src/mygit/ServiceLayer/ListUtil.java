package mygit.ServiceLayer;

import mygit.DataStructures.MyArrayList;

public class ListUtil {

    public static String[] toArray(MyArrayList<String> list) {
        String[] result = new String[list.size()];
        for (int i = 0; i < result.length; i++)
            result[i] = list.get(i);
        return result;
    }
}