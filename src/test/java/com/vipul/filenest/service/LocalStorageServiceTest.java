package com.vipul.filenest.service;

import com.vipul.filenest.exception.ResourceNotFoundException;
import com.vipul.filenest.service.impl.LocalStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LocalStorageServiceTest {

    // temporary directory for testing file storage
    @TempDir
    Path tempDir;

    @Test
    void storeBytes_ShouldWriteBytesToDisk() throws IOException {
        LocalStorageService storageService =
                new LocalStorageService(tempDir.toString());

        byte[] content = "Hello World".getBytes();
        String storedName = "test.txt";

        storageService.storeBytes(content, storedName);

        Path storedFile = tempDir.resolve(storedName);

        assertTrue(Files.exists(storedFile));
        assertArrayEquals(content, Files.readAllBytes(storedFile));
    }

    @Test
    void store_ShouldWriteMultipartFileToDisk() throws IOException {
        LocalStorageService storageService =
                new LocalStorageService(tempDir.toString());

        MultipartFile file = new MockMultipartFile(
                "file",
                "original.txt",
                "text/plain",
                "Hello World".getBytes()
        );

        String storedName = "stored-file.txt";

        String result = storageService.store(file, storedName);

        Path storedFile = tempDir.resolve(storedName);

        assertTrue(Files.exists(storedFile));
        assertEquals(storedFile.toString(), result);
        assertArrayEquals(
                "Hello World".getBytes(),
                Files.readAllBytes(storedFile)
        );
    }

    @Test
    void retrieve_ShouldReturnStoredBytes() throws IOException {
        LocalStorageService storageService =
                new LocalStorageService(tempDir.toString());

        byte[] expectedContent = "Hello World".getBytes();

        Files.write(
                tempDir.resolve("test.txt"),
                expectedContent
        );

        byte[] result = storageService.retrieve("test.txt");

        assertArrayEquals(expectedContent, result);
    }

    @Test
    void retrieve_ShouldThrowResourceNotFoundException_WhenFileDoesNotExist() {
        LocalStorageService storageService =
                new LocalStorageService(tempDir.toString());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> storageService.retrieve("missing.txt")
        );

        assertEquals(
                "File not found on disk: missing.txt",
                exception.getMessage()
        );
    }

    @Test
    void delete_ShouldRemoveFileFromDisk() throws IOException {
        LocalStorageService storageService =
                new LocalStorageService(tempDir.toString());

        Path file = tempDir.resolve("test.txt");

        Files.write(file, "Hello World".getBytes());

        assertTrue(Files.exists(file));

        storageService.delete("test.txt");

        assertFalse(Files.exists(file));
    }

    @Test
    void delete_ShouldNotThrowException_WhenFileDoesNotExist() {
        LocalStorageService storageService =
                new LocalStorageService(tempDir.toString());

        assertDoesNotThrow(
                () -> storageService.delete("does-not-exist.txt")
        );
    }
}