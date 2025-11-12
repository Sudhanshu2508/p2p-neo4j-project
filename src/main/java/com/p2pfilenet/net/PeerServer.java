package com.p2pfilenet.net;

import com.p2pfilenet.db.Neo4jService;
import org.apache.commons.io.FileUtils;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;

public class PeerServer implements Runnable {
    private final int port;
    private final String storageDir;
    private final Neo4jService neo;

    public PeerServer(int port, String storageDir, Neo4jService neo) {
        this.port = port;
        this.storageDir = storageDir;
        this.neo = neo;
    }

    @Override
    public void run() {
        try (ServerSocket ss = new ServerSocket(port)) {
            while (true) {
                Socket sock = ss.accept();
                new Thread(() -> handle(sock)).start();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    void handle(Socket s) {
        try (DataInputStream in = new DataInputStream(s.getInputStream());
             DataOutputStream out = new DataOutputStream(s.getOutputStream())) {

            String cmd = in.readUTF();
            if ("PUT_CHUNK".equals(cmd)) {
                String chunkId = in.readUTF();
                long len = in.readLong();
                byte[] data = in.readNBytes((int) len);
                java.io.File chunkFile = Path.of(storageDir, chunkId + ".chunk").toFile();
                FileUtils.writeByteArrayToFile(chunkFile, data);
                out.writeUTF("OK");
                out.flush();
            } else if ("GET_CHUNK".equals(cmd)) {
                String chunkId = in.readUTF();
                java.io.File chunkFile = Path.of(storageDir, chunkId + ".chunk").toFile();
                if (!chunkFile.exists()) {
                    out.writeUTF("NOT_FOUND");
                } else {
                    byte[] data = FileUtils.readFileToByteArray(chunkFile);
                    out.writeUTF("OK");
                    out.writeLong(data.length);
                    out.write(data);
                }
                out.flush();
            } else {
                out.writeUTF("UNKNOWN");
                out.flush();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
