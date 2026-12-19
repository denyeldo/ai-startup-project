package com.example.demo.service;

import com.example.demo.dto.EmbeddingResult;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import com.example.demo.dto.SimilarityResult;
import com.example.demo.util.CosineSimilarityUtil;

@Service
public class EmbeddingService {

    private final EmbeddingModel embeddingModel;

    public EmbeddingService(
            @Qualifier("ollamaEmbeddingModel") EmbeddingModel embeddingModel) {

        this.embeddingModel = embeddingModel;
    }

    public EmbeddingResult generateEmbedding(String text) {

        float[] embedding = embeddingModel.embed(text);

        return new EmbeddingResult(
                text,
                embedding.length,
                embedding
        );
    }

    public SimilarityResult compare(
            String text1,
            String text2) {

        float[] embedding1 = embeddingModel.embed(text1);

        float[] embedding2 = embeddingModel.embed(text2);

        double similarity =
                CosineSimilarityUtil.calculate(
                        embedding1,
                        embedding2
                );

        return new SimilarityResult(
                text1,
                text2,
                similarity
        );
    }
}