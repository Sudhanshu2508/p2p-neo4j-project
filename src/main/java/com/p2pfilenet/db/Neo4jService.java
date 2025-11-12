package com.p2pfilenet.db;

import com.p2pfilenet.storage.FileChunker;
import org.neo4j.driver.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Neo4jService implements AutoCloseable {
    private final Driver driver;

    public Neo4jService(String uri, String user, String pass) {
        driver = GraphDatabase.driver(uri, AuthTokens.basic(user, pass));
    }

    public void ensureIndices() {
        try (Session s = driver.session()) {
            s.writeTransaction(tx -> tx.run("CREATE CONSTRAINT IF NOT EXISTS FOR (p:Peer) REQUIRE p.id IS UNIQUE"));
            s.writeTransaction(tx -> tx.run("CREATE CONSTRAINT IF NOT EXISTS FOR (f:File) REQUIRE f.name IS UNIQUE"));
        }
    }

    public void registerPeer(String peerId, String host, int port) {
        try (Session s = driver.session()) {
            s.writeTransaction(tx -> tx.run("MERGE (p:Peer {id:$id}) SET p.host=$host, p.port=$port, p.trust=coalesce(p.trust,0.5)",
                    Map.of("id", peerId, "host", host, "port", port)));
        }
    }

    public void registerFile(String peerId, String filename, List<FileChunker.Chunk> chunks) {
        try (Session s = driver.session()) {
            s.writeTransaction(tx -> {
                tx.run("MERGE (f:File {name:$name}) SET f.size = coalesce(f.size,0)", Map.of("name", filename));
                tx.run("MERGE (p:Peer {id:$id})", Map.of("id", peerId));
                tx.run("MERGE (p:Peer {id:$id})-[:HAS_FILE]->(f:File {name:$name})", Map.of("id", peerId, "name", filename));
                // Add chunk nodes
                for (FileChunker.Chunk c : chunks) {
                    tx.run("MERGE (c:Chunk {id:$cid}) SET c.size=$size", Map.of("cid", c.chunkId(), "size", c.data().length));
                    tx.run("MATCH (p:Peer {id:$id}), (c:Chunk {id:$cid}) MERGE (p)-[:STORES]->(c)", Map.of("id", peerId, "cid", c.chunkId()));
                    tx.run("MATCH (f:File {name:$name}), (c:Chunk {id:$cid}) MERGE (f)-[:HAS_CHUNK]->(c)", Map.of("name", filename, "cid", c.chunkId()));
                }
                return null;
            });
        }
    }

    public List<String> findPeersWithFile(String filename) {
        try (Session s = driver.session()) {
            return s.readTransaction(tx -> {
                var rs = tx.run("MATCH (p:Peer)-[:HAS_FILE]->(f:File {name:$name}) RETURN p.id AS id", Map.of("name", filename));
                List<String> out = new ArrayList<>();
                while (rs.hasNext()) out.add(rs.next().get("id").asString());
                return out;
            });
        }
    }

    public List<String> getFileChunkIds(String filename) {
        try (Session s = driver.session()) {
            return s.readTransaction(tx -> {
                var rs = tx.run("MATCH (f:File {name:$name})-[:HAS_CHUNK]->(c:Chunk) RETURN c.id AS id ORDER BY c.id", Map.of("name", filename));
                List<String> out = new ArrayList<>();
                while (rs.hasNext()) out.add(rs.next().get("id").asString());
                return out;
            });
        }
    }

    // For RecommendationService we might need to return host:port pairs by peer id
    public String getPeerAddress(String peerId) {
        try (Session s = driver.session()) {
            return s.readTransaction(tx -> {
                var r = tx.run("MATCH (p:Peer {id:$id}) RETURN p.host AS host, p.port AS port", Map.of("id", peerId));
                if (!r.hasNext()) return null;
                var rec = r.next();
                return "peer://" + rec.get("host").asString() + ":" + rec.get("port").asInt();
            });
        }
    }

    public List<Map<String,Object>> recommendByCommonFiles(String peerId, String filename, int limit) {
        try (Session s = driver.session()) {
            return s.readTransaction(tx -> {
                var rs = tx.run(
                    "MATCH (me:Peer {id:$me})-[:HAS_FILE]->(f:File)<-[:HAS_FILE]-(other:Peer) " +
                    "WHERE other.id <> $me AND f.name <> $filename " +
                    "RETURN other.id AS id, count(f) AS common ORDER BY common DESC LIMIT $lim",
                    Map.of("me", peerId, "filename", filename, "lim", limit));
                List<Map<String,Object>> out = new ArrayList<>();
                while (rs.hasNext()) out.add(rs.next().asMap());
                return out;
            });
        }
    }

    @Override
    public void close() { driver.close(); }
}
