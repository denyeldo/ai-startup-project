package com.example.demo.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Locale;

@Service
public class DocumentReaderService {

    public List<Document> read(MultipartFile file) {

        if (file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Uploaded file is empty");
        }

        String filename = file.getOriginalFilename();

        if (filename == null || filename.isBlank()) {
            throw new IllegalArgumentException(
                    "Filename is required");
        }

        String normalizedFilename =
                filename.toLowerCase(Locale.ROOT);

        Resource resource = file.getResource();

        if (normalizedFilename.endsWith(".pdf")) {

            return new PagePdfDocumentReader(resource)
                    .get();

        } else if (normalizedFilename.endsWith(".txt")) {

            return new TextReader(resource)
                    .get();

        } else if (normalizedFilename.endsWith(".docx")) {

            return new TikaDocumentReader(resource)
                    .get();

        }

        throw new IllegalArgumentException(
                "Unsupported document format");
    }
}