package com.p2pfilenet.storage;

import org.apache.commons.io.FileUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Formatter;
import java.util.List;

public class FileChunker {

    private final String storageDir;

    public FileChunker(String storageDir) {
        this.storageDir = storageDir;
    }

    public static class Chunk {
        private final String chunkId;
        private final byte[] data;
        public Chunk(String chunkId, byte[] data) { this.chunkId = chunkId; this.data = data; }
        public String chunkId() { return chunkId; }
        public byte[] data() { return data; }
    }

    public List<Chunk> chunkFile(String filePath, int chunkSize) throws Exception {
        byte[] all = Files.readAllBytes(Path.of(filePath));
        List<Chunk> res = new ArrayList<>();
        int idx=0;
        int pos=0;
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        while (pos < all.length) {
            int len = Math.min(chunkSize, all.length - pos);
            byte[] part = new byte[len];
            System.arraycopy(all, pos, part, 0, len);
            md.reset();
            md.update(part);
            String id = sha256Hex(md.digest()) + "-" + idx++;
            res.add(new Chunk(id, part));
            // persist locally
            FileUtils.writeByteArrayToFile(Path.of(storageDir, id + ".chunk").toFile(), part);
            pos += len;
        }
        return res;
    }

    public void reassemble(byte[][] chunks, String outPath) throws Exception {
        int total = 0;
        for (byte[] c: chunks) total += c.length;
        byte[] all = new byte[total];
        int pos=0;
        for (byte[] c: chunks) {
            System.arraycopy(c, 0, all, pos, c.length);
            pos += c.length;
        }
        Files.write(Path.of(outPath), all);
    }

    private static String sha256Hex(byte[] bytes) {
        try (Formatter f = new Formatter()) {
            for (byte b: bytes) f.format("%02x", b);
            return f.toString();
        }
    }
}
