package mygit.Algorithms;

import mygit.Exception.HashException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class Sha1Hasher implements Hasher {

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    @Override
    public String hashBlob(byte[] content) {
        return hash("blob", content);
    }

    @Override
    public String hashCommit(String metadata) {
        return hash("commit", metadata.getBytes(StandardCharsets.UTF_8));
    }

    private String hash(String type, byte[] content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] header = (type + " " + content.length + "\0").getBytes(StandardCharsets.UTF_8);
            digest.update(header);
            digest.update(content);
            return toHex(digest.digest());
        }
        catch (NoSuchAlgorithmException e) {
            throw new HashException("SHA-1 is not available on this machine", e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte x : bytes) {
            int v = x & 0xFF;
            sb.append(HEX[v >>> 4]);
            sb.append(HEX[v & 0x0F]);
        }
        return sb.toString();
    }
}