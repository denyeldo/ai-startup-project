package com.example.demo.util;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public final class DocumentIdUtil {

    private DocumentIdUtil() {
    }

    public static String toUuid(String documentId) {

        return UUID.nameUUIDFromBytes(
                documentId.getBytes(
                        StandardCharsets.UTF_8
                )
        ).toString();
    }
}