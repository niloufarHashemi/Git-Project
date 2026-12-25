package mygit.View;

import mygit.Exception.InvalidInputException;

public class CommandParser {

    public String[] parse(String line) {
        String[] tokens = new String[4];
        int count = 0;
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        boolean hasToken = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
                hasToken = true;
            }
            else if (!inQuotes && (c == ' ' || c == '\t')) {
                if (hasToken) {
                    tokens = ensureRoom(tokens, count);
                    tokens[count++] = current.toString();
                    current.setLength(0);
                    hasToken = false;
                }
            }
            else {
                current.append(c);
                hasToken = true;
            }
        }
        if (inQuotes)
            throw new InvalidInputException("Missing closing quote (\")");
        if (hasToken) {
            tokens = ensureRoom(tokens, count);
            tokens[count++] = current.toString();
        }
        String[] exact = new String[count];
        for (int i = 0; i < count; i++) {
            exact[i] = tokens[i];
        }
        return exact;
    }

    private static String[] ensureRoom(String[] tokens, int count) {
        if (count < tokens.length)
            return tokens;
        String[] bigger = new String[tokens.length * 2];
        for (int i = 0; i < count; i++) {
            bigger[i] = tokens[i];
        }
        return bigger;
    }
}