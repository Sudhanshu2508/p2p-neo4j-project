P2P FileNet - Quick run instructions

Requirements:
- Java 17+
- Maven
- Docker
- Ports 7474 and 7687 (Neo4j) and 9001/9002 (peers) available

1) Start Neo4j:
   docker-compose up -d
   Wait ~10-20s for Neo4j to initialize.

2) Build:
   mvn -B package

3) Start two peers in separate terminals:
   mkdir -p storage/A
   java -jar target/p2p-filenet.jar --peer.port=9001 --peer.storage=storage/A --neo4j.uri=bolt://localhost:7687 --neo4j.user=neo4j --neo4j.pass=password --peer.id=peer-A --peer.host=localhost

   mkdir -p storage/B
   java -jar target/p2p-filenet.jar --peer.port=9002 --peer.storage=storage/B --neo4j.uri=bolt://localhost:7687 --neo4j.user=neo4j --neo4j.pass=password --peer.id=peer-B --peer.host=localhost

4) On each peer console:
   register

5) From peer-A:
   upload /full/path/to/file.txt peer://localhost:9002

6) From peer-B:
   search file.txt
   recommend file.txt
   download file.txt peer://localhost:9001

Notes:
- This is an MVP prototype. Add encryption, TLS, multi-source downloads, and NAT traversal for production.
