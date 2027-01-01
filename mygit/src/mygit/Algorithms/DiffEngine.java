package mygit.Algorithms;

import mygit.DataStructures.MyArrayList;

public class DiffEngine {

    public MyArrayList<String> lines(String text) {
        MyArrayList<String> result = new MyArrayList<>();
        int start = 0;
        while (start < text.length()) {
            int end = text.indexOf('\n', start);
            end = end < 0 ? text.length() : end + 1;
            result.add(text.substring(start, end));
            start = end;
        }
        return result;
    }

    private int[] match(MyArrayList<String> a, MyArrayList<String> b) {
        int n = a.size(), m = b.size();
        String[] x = new String[n];
        String[] y = new String[m];
        for (int i = 0; i < n; i++)
            x[i] = strip(a.get(i));
        for (int j = 0; j < m; j++)
            y[j] = strip(b.get(j));

        // length[i][j] = LCS length of x[i..] and y[j..]
        int[][] length = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--) {
            for (int j = m - 1; j >= 0; j--) {
                if (x[i].equals(y[j]))
                    length[i][j] = length[i + 1][j + 1] + 1;
                else
                    length[i][j] = Math.max(length[i + 1][j], length[i][j + 1]);
            }
        }

        int[] partner = new int[n];
        for (int i = 0; i < n; i++)
            partner[i] = -1;
        int i = 0, j = 0;
        while (i < n && j < m) {
            if (x[i].equals(y[j]))
                partner[i++] = j++;
            else if (length[i + 1][j] >= length[i][j + 1])
                i++;
            else
                j++;
        }
        return partner;
    }

    public MyArrayList<String> diff(String oldText, String newText) {
        MyArrayList<String> a = lines(oldText);
        MyArrayList<String> b = lines(newText);
        int[] partner = match(a, b);
        MyArrayList<String> out = new MyArrayList<>();
        int j = 0;
        for (int i = 0; i < a.size(); i++) {
            if (partner[i] < 0) {
                out.add("-" + strip(a.get(i)));
                continue;
            }
            while (j < partner[i])
                out.add("+" + strip(b.get(j++)));
            out.add(" " + strip(a.get(i)));
            j++;
        }
        while (j < b.size())
            out.add("+" + strip(b.get(j++)));
        return out;
    }

    public MergeResult merge(String baseText, String oursText, String theirsText) {
        MyArrayList<String> base = lines(baseText);
        MyArrayList<String> ours = lines(oursText);
        MyArrayList<String> theirs = lines(theirsText);
        int[] inOurs = match(base, ours);
        int[] inTheirs = match(base, theirs);

        StringBuilder out = new StringBuilder();
        boolean conflict = false;
        int b = 0, o = 0, t = 0;
        for (int i = 0; i <= base.size(); i++) {
            boolean end = i == base.size();
            if (!end && (inOurs[i] < 0 || inTheirs[i] < 0))
                continue;
            int oEnd = end ? ours.size() : inOurs[i];
            int tEnd = end ? theirs.size() : inTheirs[i];

            if (equal(ours, o, oEnd, base, b, i))
                append(out, theirs, t, tEnd);
            else if (equal(theirs, t, tEnd, base, b, i) || equal(ours, o, oEnd, theirs, t, tEnd))
                append(out, ours, o, oEnd);
            else {
                conflict = true;
                appendConflict(out, ours, o, oEnd, theirs, t, tEnd);
            }
            if (!end) {
                append(out, ours, oEnd, oEnd + 1);
                b = i + 1;
                o = oEnd + 1;
                t = tEnd + 1;
            }
        }
        return new MergeResult(out.toString(), conflict);
    }

    private void appendConflict(StringBuilder out, MyArrayList<String> ours, int o, int oEnd,
                                MyArrayList<String> theirs, int t, int tEnd) {
        while (o < oEnd && t < tEnd && strip(ours.get(o)).equals(strip(theirs.get(t)))) {
            append(out, ours, o, o + 1);
            o++;
            t++;
        }
        int same = 0;
        while (o < oEnd - same && t < tEnd - same
                && strip(ours.get(oEnd - 1 - same)).equals(strip(theirs.get(tEnd - 1 - same))))
            same++;
        newLine(out);
        out.append("<<<<<<< ours\n");
        append(out, ours, o, oEnd - same);
        newLine(out);
        out.append("=======\n");
        append(out, theirs, t, tEnd - same);
        newLine(out);
        out.append(">>>>>>> theirs\n");
        append(out, ours, oEnd - same, oEnd);
    }

    private static void append(StringBuilder out, MyArrayList<String> list, int from, int to) {
        for (int i = from; i < to; i++) {
            newLine(out);
            out.append(list.get(i));
        }
    }

    private static void newLine(StringBuilder out) {
        if (!out.isEmpty() && out.charAt(out.length() - 1) != '\n')
            out.append('\n');
    }

    private static boolean equal(MyArrayList<String> a, int aFrom, int aTo,
                                 MyArrayList<String> b, int bFrom, int bTo) {
        if (aTo - aFrom != bTo - bFrom)
            return false;
        for (int i = 0; i < aTo - aFrom; i++) {
            if (!strip(a.get(aFrom + i)).equals(strip(b.get(bFrom + i))))
                return false;
        }
        return true;
    }

    private static String strip(String line) {
        int end = line.length();
        while (end > 0 && (line.charAt(end - 1) == '\n' || line.charAt(end - 1) == '\r'))
            end--;
        return line.substring(0, end);
    }
}
