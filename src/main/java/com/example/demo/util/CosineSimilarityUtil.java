package com.example.demo.util;

public final class CosineSimilarityUtil {

    private CosineSimilarityUtil() {
    }

    public static double calculate(float[] a, float[] b) {

        if (a == null || b == null ||
                a.length == 0 ||
                a.length != b.length) {

            throw new IllegalArgumentException(
                    "Vectors must have matching dimensions"
            );
        }

        double dotProduct = 0.0;
        double magnitudeA = 0.0;
        double magnitudeB = 0.0;

        for (int i = 0; i < a.length; i++) {

            dotProduct += (double) a[i] * b[i];

            magnitudeA += (double) a[i] * a[i];

            magnitudeB += (double) b[i] * b[i];
        }

        if (magnitudeA == 0 || magnitudeB == 0) {

            throw new IllegalArgumentException(
                    "Zero magnitude vector is not supported"
            );
        }

        double similarity = dotProduct /
                (Math.sqrt(magnitudeA) *
                        Math.sqrt(magnitudeB));

        return Math.max(-1.0, Math.min(1.0, similarity));
    }
}