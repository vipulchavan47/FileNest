package com.vipul.filenest.service.impl;

import com.vipul.filenest.exception.ResourceNotFoundException;
import com.vipul.filenest.service.StorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

@Service
public class LocalStorageService implements StorageService {

    private final Path storagePath;

    public LocalStorageService(@Value("${storage.base-path}") String basePath) {
        this.storagePath = Paths.get(basePath).toAbsolutePath().normalize();
        try {
            Files.createDirectories(storagePath);
        } catch (IOException e) {
            throw new RuntimeException("Could not create storage directory", e);
        }
    }

    @Override
    public String store(MultipartFile file, String storedName) {
        Path targetPath = storagePath.resolve(storedName);
        try {
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            return targetPath.toString();
        } catch (IOException e) {
            throw new RuntimeException("Failed to store file", e);
        }
    }

    @Override
    public void storeBytes(byte[] bytes, String storedName) {
        Path targetPath = storagePath.resolve(storedName);
        try {
            Files.write(targetPath, bytes);
        } catch (IOException e) {
            throw new RuntimeException("Failed to store file", e);
        }
    }

    @Override
    public byte[] retrieve(String storedName) {
        Path filePath = storagePath.resolve(storedName);
        try {
            return Files.readAllBytes(filePath);
        } catch (IOException e) {
            throw new ResourceNotFoundException("File not found on disk: " + storedName);
        }
    }

    @Override
    public void delete(String storedName) {
        Path filePath = storagePath.resolve(storedName);
        try {
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            throw new RuntimeException("Failed to delete file from disk", e);
        }
    }
}
