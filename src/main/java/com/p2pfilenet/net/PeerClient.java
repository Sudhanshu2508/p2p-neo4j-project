package com.p2pfilenet.net;

import com.p2pfilenet.config.Config;

import java.io.*;
import java.net.Socket;

public class PeerClient {
    private final Config cfg;

    public PeerClient(Config cfg) { this.cfg = cfg; }

    public void sendChunkToPeer(String peerUri, String chunkId, byte[] data) throws Exception {
        // peerUri format: peer://host:port
        String[] parts = peerUri.replace("peer://", "").split(":");
        String host = parts[0];
        int port = Integer.parseInt(parts[1]);
        try (Socket s = new Socket(host, port);
             DataOutputStream out = new DataOutputStream(s.getOutputStream());
             DataInputStream in = new DataInputStream(s.getInputStream())) {
            out.writeUTF("PUT_CHUNK");
            out.writeUTF(chunkId);
            out.writeLong(data.length);
            out.write(data);
            out.flush();
            String resp = in.readUTF();
            if (!"OK".equals(resp)) throw new IOException("PUT failed: " + resp);
        }
    }

    public byte[] requestChunkFromPeer(String peerUri, String chunkId) throws Exception {
        String[] parts = peerUri.replace("peer://", "").split(":");
        String host = parts[0];
        int port = Integer.parseInt(parts[1]);
        try (Socket s = new Socket(host, port);
             DataOutputStream out = new DataOutputStream(s.getOutputStream());
             DataInputStream in = new DataInputStream(s.getInputStream())) {
            out.writeUTF("GET_CHUNK");
            out.writeUTF(chunkId);
            out.flush();
            String resp = in.readUTF();
            if ("NOT_FOUND".equals(resp)) return null;
            if (!"OK".equals(resp)) throw new IOException("GET failed: " + resp);
            long len = in.readLong();
            byte[] data = in.readNBytes((int) len);
            return data;
        }
    }
}
