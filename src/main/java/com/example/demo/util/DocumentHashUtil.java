package com.example.demo.util;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class DocumentHashUtil {

    private DocumentHashUtil() {
    }

    public static String calculateSha256(
            MultipartFile file) {

        try (InputStream inputStream =
                     file.getInputStream()) {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] buffer = new byte[8192];

            int bytesRead;

            while ((bytesRead =
                    inputStream.read(buffer)) != -1) {

                digest.update(
                        buffer,
                        0,
                        bytesRead
                );
            }

            byte[] hash = digest.digest();

            return HexFormat.of().formatHex(hash);

        } catch (IOException |
                 NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "Unable to calculate document hash",
                    exception
            );
        }
    }
}