package com.fleetsphere.files;

import com.fleetsphere.common.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

@Service
public class SecureFileStorageService {

    private final Path root;

    public SecureFileStorageService(@Value("${fleet.storage.upload-dir}") String uploadDir) {
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String store(MultipartFile file, String prefix) {
        if (file.isEmpty()) {
            throw new BusinessException("Uploaded file is empty");
        }
        String original = file.getOriginalFilename() == null ? "document" : file.getOriginalFilename();
        String safeOriginal = Paths.get(original).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        String extension = "";
        int dot = safeOriginal.lastIndexOf('.');
        if (dot >= 0) {
            extension = safeOriginal.substring(dot).toLowerCase(Locale.ROOT);
        }
        if (!extension.matches("\\.(pdf|jpg|jpeg|png|doc|docx|xls|xlsx)$")) {
            throw new BusinessException("Unsupported document type");
        }
        if (!hasValidSignature(file, extension)) {
            throw new BusinessException("File content does not match its extension");
        }
        String storedName = prefix + "_" + UUID.randomUUID() + extension;
        try {
            Files.createDirectories(root);
            Path target = root.resolve(storedName).normalize();
            if (!target.startsWith(root)) {
                throw new BusinessException("Invalid storage path");
            }
            try (var input = file.getInputStream()) {
                Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return storedName;
        } catch (IOException ex) {
            throw new BusinessException("Could not store document: " + ex.getMessage());
        }
    }

    private boolean hasValidSignature(MultipartFile file, String extension) {
        try (var input = file.getInputStream()) {
            byte[] header = input.readNBytes(8);
            if (extension.equals(".pdf")) {
                return header.length >= 5 && header[0] == '%' && header[1] == 'P'
                        && header[2] == 'D' && header[3] == 'F';
            }
            if (extension.equals(".jpg") || extension.equals(".jpeg")) {
                return header.length >= 3 && (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8
                        && (header[2] & 0xFF) == 0xFF;
            }
            if (extension.equals(".png")) {
                return header.length >= 8 && (header[0] & 0xFF) == 0x89 && header[1] == 'P'
                        && header[2] == 'N' && header[3] == 'G' && (header[4] & 0xFF) == 0x0D
                        && (header[5] & 0xFF) == 0x0A && (header[6] & 0xFF) == 0x1A
                        && (header[7] & 0xFF) == 0x0A;
            }
            if (extension.equals(".docx") || extension.equals(".xlsx")) {
                return header.length >= 4 && header[0] == 'P' && header[1] == 'K'
                        && (header[2] == 0x03 || header[2] == 0x05 || header[2] == 0x07);
            }
            if (extension.equals(".doc") || extension.equals(".xls")) {
                return header.length >= 8 && (header[0] & 0xFF) == 0xD0 && (header[1] & 0xFF) == 0xCF
                        && (header[2] & 0xFF) == 0x11 && (header[3] & 0xFF) == 0xE0
                        && (header[4] & 0xFF) == 0xA1 && (header[5] & 0xFF) == 0xB1
                        && (header[6] & 0xFF) == 0x1A && (header[7] & 0xFF) == 0xE1;
            }
            return false;
        } catch (IOException ex) {
            throw new BusinessException("Could not inspect document: " + ex.getMessage());
        }
    }

    public Resource load(String storedName) {
        Path target = root.resolve(storedName).normalize();
        if (!target.startsWith(root) || !Files.exists(target)) {
            throw new BusinessException("Document not found", HttpStatus.NOT_FOUND);
        }
        try {
            return new UrlResource(target.toUri());
        } catch (IOException ex) {
            throw new BusinessException("Could not read document");
        }
    }
}
