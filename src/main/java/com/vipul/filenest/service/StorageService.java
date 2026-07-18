package com.vipul.filenest.service;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {
    String store(MultipartFile file, String storedName);
    void storeBytes(byte[] bytes, String storedName);
    byte[] retrieve(String storedName);
    void delete(String storedName);
}
