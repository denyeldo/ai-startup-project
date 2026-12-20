package com.example.demo.service;

import com.example.demo.dto.DocumentRequest;
import com.example.demo.dto.KnowledgeDocument;
import com.example.demo.dto.SearchRequest;
import com.example.demo.dto.SearchResult;
import com.example.demo.repo.InMemoryVectorStore;
import com.example.demo.util.CosineSimilarityUtil;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
public class InMemorySemanticSearchService {

    private final EmbeddingModel embeddingModel;
    private final InMemoryVectorStore vectorStore;

    public InMemorySemanticSearchService(
            @Qualifier("ollamaEmbeddingModel") EmbeddingModel embeddingModel,
            InMemoryVectorStore vectorStore) {

        this.embeddingModel = embeddingModel;
        this.vectorStore = vectorStore;
    }

    public void ingest(DocumentRequest request) {

        float[] embedding = embeddingModel.embed(
                request.text()
        );

        KnowledgeDocument document =
                new KnowledgeDocument(
                        request.id(),
                        request.text(),
                        request.category(),
                        embedding
                );

        vectorStore.save(document);
    }

    public List<SearchResult> search(
            SearchRequest request) {

        float[] queryEmbedding =
                embeddingModel.embed(request.query());

        return vectorStore.findAll()
                .stream()
                .map(document -> {

                    double similarity =
                            CosineSimilarityUtil.calculate(
                                    queryEmbedding,
                                    document.embedding()
                            );

                    return new SearchResult(
                            document.id(),
                            document.text(),
                            document.category(),
                            similarity
                    );
                })
                .filter(result ->
                        result.similarity() >=
                                request.minSimilarity()
                )
                .sorted(
                        Comparator.comparingDouble(
                                        SearchResult::similarity
                                ).reversed()
                                .thenComparing(SearchResult::id)
                )
                .limit(request.topK())
                .toList();
    }

    public void delete(String id) {
        vectorStore.delete(id);
    }

    public int count() {
        return vectorStore.count();
    }
}