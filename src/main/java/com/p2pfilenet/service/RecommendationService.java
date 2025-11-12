package com.p2pfilenet.service;

import com.p2pfilenet.db.Neo4jService;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class RecommendationService {
    private final Neo4jService neo;

    public RecommendationService(Neo4jService neo) { this.neo = neo; }

    public List<String> recommendPeers(String myPeerId, String filename, int limit) {
        // simple recommender: peers who share other files with me (common files), filtered by trust (not implemented fully)
        List<Map<String,Object>> raw = neo.recommendByCommonFiles(myPeerId, filename, limit);
        List<String> out = new ArrayList<>();
        for (Map<String,Object> r : raw) out.add((String) r.get("id"));
        return out;
    }
}
