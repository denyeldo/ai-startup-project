package com.example.demo.repo;

import com.example.demo.dto.KnowledgeDocument;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryVectorStore {

    private final Map<String, KnowledgeDocument> documents =
            new ConcurrentHashMap<>();

    public void save(KnowledgeDocument document) {
        documents.put(document.id(), document);
    }

    public List<KnowledgeDocument> findAll() {
        return List.copyOf(documents.values());
    }

    public void delete(String id) {
        documents.remove(id);
    }

    public int count() {
        return documents.size();
    }
}