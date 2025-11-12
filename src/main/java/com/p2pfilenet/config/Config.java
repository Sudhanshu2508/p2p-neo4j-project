package com.p2pfilenet.config;

import java.net.InetAddress;
import java.util.UUID;

public class Config {
    private final int port;
    private final String storageDir;
    private final String neoUri;
    private final String neoUser;
    private final String neoPass;
    private final String peerId;
    private final String host;

    public Config(int port, String storageDir, String neoUri, String neoUser, String neoPass, String peerId, String host) {
        this.port = port;
        this.storageDir = storageDir;
        this.neoUri = neoUri;
        this.neoUser = neoUser;
        this.neoPass = neoPass;
        this.peerId = peerId;
        this.host = host;
    }

    public static Config fromArgs(String[] args) throws Exception {
        int port = 9001;
        String storage = "storage";
        String neoUri = "bolt://localhost:7687";
        String neoUser = "neo4j";
        String neoPass = "password";
        String peerId = UUID.randomUUID().toString();
        String host = InetAddress.getLocalHost().getHostAddress();

        for (String a : args) {
            if (a.startsWith("--peer.port=")) port = Integer.parseInt(a.split("=")[1]);
            if (a.startsWith("--peer.storage=")) storage = a.split("=")[1];
            if (a.startsWith("--neo4j.uri=")) neoUri = a.split("=")[1];
            if (a.startsWith("--neo4j.user=")) neoUser = a.split("=")[1];
            if (a.startsWith("--neo4j.pass=")) neoPass = a.split("=")[1];
            if (a.startsWith("--peer.id=")) peerId = a.split("=")[1];
            if (a.startsWith("--peer.host=")) host = a.split("=")[1];
        }
        return new Config(port, storage, neoUri, neoUser, neoPass, peerId, host);
    }

    public int port() { return port; }
    public String storageDir() { return storageDir; }
    public String neoUri() { return neoUri; }
    public String neoUser() { return neoUser; }
    public String neoPass() { return neoPass; }
    public String peerId() { return peerId; }
    public String host() { return host; }
}
