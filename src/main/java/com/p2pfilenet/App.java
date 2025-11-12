package com.p2pfilenet;

import com.p2pfilenet.config.Config;
import com.p2pfilenet.db.Neo4jService;
import com.p2pfilenet.net.PeerServer;
import com.p2pfilenet.net.PeerClient;
import com.p2pfilenet.storage.FileChunker;
import com.p2pfilenet.service.RecommendationService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

public class App {
    public static void main(String[] args) throws Exception {
        Config cfg = Config.fromArgs(args);

        // ensure storage directory exists
        Files.createDirectories(Path.of(cfg.storageDir()));

        Neo4jService neo = new Neo4jService(cfg.neoUri(), cfg.neoUser(), cfg.neoPass());
        neo.ensureIndices();

        // start peer server thread
        PeerServer server = new PeerServer(cfg.port(), cfg.storageDir(), neo);
        new Thread(server).start();

        System.out.printf("Peer started on port %d, storage=%s%n", cfg.port(), cfg.storageDir());

        PeerClient client = new PeerClient(cfg);
        FileChunker chunker = new FileChunker(cfg.storageDir());
        RecommendationService recommender = new RecommendationService(neo);

        Scanner sc = new Scanner(System.in);
        printHelp();
        while (true) {
            System.out.print("> ");
            String line = sc.nextLine().trim();
            if (line.isEmpty()) continue;
            String[] parts = line.split("\\s+", 2);
            String cmd = parts[0].toLowerCase();
            String rest = parts.length>1?parts[1]:"";

            try {
                switch (cmd) {
                    case "help" -> printHelp();
                    case "exit" -> { neo.close(); System.exit(0); }
                    case "register" -> {
                        neo.registerPeer(cfg.peerId(), cfg.host(), cfg.port());
                        System.out.println("Registered peer in Neo4j: " + cfg.peerId());
                    }
                    case "upload" -> {
                        // usage: upload /path/to/file peer://host:port
                        String[] p = rest.split("\\s+");
                        if (p.length<2) { System.out.println("usage: upload <filepath> <peerUri>"); break; }
                        String filepath = p[0];
                        String target = p[1];
                        var chunks = chunker.chunkFile(filepath, 1024*256); // 256KB chunks
                        System.out.println("Created " + chunks.size() + " chunks.");
                        // upload chunks to target peer
                        for (var c : chunks) {
                            client.sendChunkToPeer(target, c.chunkId(), c.data());
                        }
                        // add file & relationships to Neo4j under this peer
                        neo.registerFile(cfg.peerId(), Path.of(filepath).getFileName().toString(), chunks);
                        System.out.println("Upload finished and metadata registered.");
                    }
                    case "search" -> {
                        // search <filename>
                        var results = neo.findPeersWithFile(rest);
                        System.out.println("Peers with file:");
                        results.forEach(r -> System.out.println(" - " + r));
                    }
                    case "recommend" -> {
                        var recs = recommender.recommendPeers(cfg.peerId(), rest, 5);
                        System.out.println("Recommended peers:");
                        recs.forEach(System.out::println);
                    }
                    case "download" -> {
                        // download <filename> <peerUriToFetchFrom>
                        String[] q = rest.split("\\s+");
                        if (q.length<2) { System.out.println("usage: download <filename> <peerUri>"); break; }
                        String filename = q[0];
                        String peerUri = q[1];
                        var chunkIds = neo.getFileChunkIds(filename);
                        if (chunkIds.isEmpty()) { System.out.println("no chunks found for " + filename); break; }
                        byte[][] received = new byte[chunkIds.size()][];
                        int i=0;
                        for (String cid : chunkIds) {
                            received[i++] = client.requestChunkFromPeer(peerUri, cid);
                        }
                        Path out = Path.of(cfg.storageDir()).resolve("downloaded-"+filename);
                        chunker.reassemble(received, out.toString());
                        System.out.println("Downloaded and reassembled to " + out);
                    }
                    default -> System.out.println("unknown cmd: " + cmd);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    static void printHelp() {
        System.out.println("Commands: register | upload <file> <peerUri> | search <filename> | recommend <filename> | download <filename> <peerUri> | help | exit");
    }
}
