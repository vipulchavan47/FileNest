package com.vipul.filenest.service;

import com.vipul.filenest.dto.UploadResponse;
import com.vipul.filenest.entity.FileEntity;
import com.vipul.filenest.entity.Folder;
import com.vipul.filenest.entity.User;
import com.vipul.filenest.exception.ResourceNotFoundException;
import com.vipul.filenest.exception.StorageQuotaExceededException;
import com.vipul.filenest.repository.FileRepository;
import com.vipul.filenest.repository.FolderRepository;
import com.vipul.filenest.repository.UserRepository;
import com.vipul.filenest.service.impl.FileServiceImpl;
import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import com.vipul.filenest.dto.FileResponse;
import com.vipul.filenest.dto.RenameFileRequest;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.lang.reflect.Field;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class FileServiceTest {
    @Mock
    UserRepository userRepository;

    @Mock
    StorageService storageService;
    
    @Mock
    FileRepository fileRepository;

    @Mock
    FolderRepository folderRepository;

    @InjectMocks
    FileServiceImpl fileService;

    @BeforeEach
    void setUp() throws Exception {

        Field field = FileServiceImpl.class
                .getDeclaredField("maxFileSize");

        field.setAccessible(true);
        field.set(fileService, 5L * 1024 * 1024);
    }

    @Test
    void uploadFile_ShouldUploadSuccessfully() throws IOException {
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .storageUsed(0)
                .storageLimit(10000L)
                .build();

        Folder folder = Folder.builder()
                .id(2L)
                .name("Documents")
                .owner(owner)
                .build();

        MultipartFile file = new MockMultipartFile(
                "file",
                "test.txt",
                "text/plain",
                "Hello World".getBytes()
        );

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        when(folderRepository.findByIdAndOwnerId(2L, 1L))
                .thenReturn(Optional.of(folder));

        when(fileRepository.findFirstByChecksumOrderByIdAsc(anyString()))
                .thenReturn(Optional.empty());

        when(fileRepository.save(any(FileEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UploadResponse response = fileService.uploadFile(file, 2L, 1L);

        assertNotNull(response);

        verify(userRepository).findById(1L);
        verify(folderRepository).findByIdAndOwnerId(2L, 1L);

        verify(fileRepository)
                .findFirstByChecksumOrderByIdAsc(anyString());

        verify(storageService)
                .storeBytes(any(byte[].class), anyString());

        verify(fileRepository)
                .save(any(FileEntity.class));

        verify(userRepository)
                .save(owner);
    }

    @Test
    public void uploadFile_ShouldThrowResourceNotFoundException(){
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
            fileService.uploadFile(new MockMultipartFile("file", "test.txt", "text/plain", "Hello World".getBytes()), 2L, 1L)
        );

        verify(userRepository).findById(1L);
        verify(folderRepository, never()).findByIdAndOwnerId(anyLong(), anyLong());
        verify(fileRepository, never()).save(any(FileEntity.class));
        verify(storageService, never()).storeBytes(any(byte[].class), anyString());
    }

    @Test
    void uploadFile_ShouldThrowStorageQuotaExceededException_WhenFileExceedsMaxSize() {
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .storageUsed(0)
                .storageLimit(10000L)
                .build();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        byte[] largeFile = new byte[5 * 1024 * 1024 + 1];

        MultipartFile file = new MockMultipartFile(
                "file",
                "large.txt",
                "text/plain",
                largeFile
        );

        assertThrows(
                StorageQuotaExceededException.class,
                () -> fileService.uploadFile(file, 2L, 1L)
        );
        
        verify(userRepository).findById(1L);

        verify(folderRepository, never())
                .findByIdAndOwnerId(anyLong(), anyLong());

        verify(fileRepository, never())
                .save(any(FileEntity.class));

        verify(storageService, never())
                .storeBytes(any(byte[].class), anyString());
    }

    @Test
    void uploadFile_ShouldThrowResourceNotFoundException_WhenFolderNotFound() {
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .storageUsed(0)
                .storageLimit(10000L)
                .build();

        MultipartFile file = new MockMultipartFile(
                "file", "test.txt", "text/plain", "Hello World".getBytes()
        );

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        when(folderRepository.findByIdAndOwnerId(2L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                fileService.uploadFile(file, 2L, 1L)
        );

        verify(userRepository).findById(1L);
        verify(folderRepository).findByIdAndOwnerId(2L, 1L);
        verify(fileRepository, never()).save(any(FileEntity.class));
        verify(storageService, never()).storeBytes(any(byte[].class), anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void uploadFile_ShouldThrowStorageQuotaExceededException_WhenUserQuotaExceeded() {
        // file is within maxFileSize, but exceeds the owner's remaining quota
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .storageUsed(9990L)
                .storageLimit(10000L)
                .build();

        MultipartFile file = new MockMultipartFile(
                "file",
                "test.txt",
                "text/plain",
                "Hello World".getBytes() // 11 bytes -> 9990 + 11 > 10000
        );

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        assertThrows(StorageQuotaExceededException.class, () ->
                fileService.uploadFile(file, null, 1L)
        );

        verify(userRepository).findById(1L);
        verify(folderRepository, never()).findByIdAndOwnerId(anyLong(), anyLong());
        verify(fileRepository, never()).save(any(FileEntity.class));
        verify(storageService, never()).storeBytes(any(byte[].class), anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void uploadFile_ShouldDeduplicate_WhenChecksumAlreadyExists() throws IOException {
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .storageUsed(0)
                .storageLimit(10000L)
                .build();

        MultipartFile file = new MockMultipartFile(
                "file",
                "dup.txt",
                "text/plain",
                "Duplicate Content".getBytes()
        );

        FileEntity existing = FileEntity.builder()
                .id(99L)
                .originalName("dup-original.txt")
                .storedName("stored-existing-name.txt")
                .checksum("irrelevant-for-mock")
                .owner(owner)
                .build();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        when(fileRepository.findFirstByChecksumOrderByIdAsc(anyString()))
                .thenReturn(Optional.of(existing));

        when(fileRepository.save(any(FileEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UploadResponse response = fileService.uploadFile(file, null, 1L);

        assertNotNull(response);

        // storage should NOT be written to again - the existing stored file is reused
        verify(storageService, never()).storeBytes(any(byte[].class), anyString());

        verify(fileRepository).findFirstByChecksumOrderByIdAsc(anyString());
        verify(fileRepository).save(any(FileEntity.class));
        verify(userRepository).save(owner);
    }

    @Test
    void uploadFile_ShouldThrowRuntimeException_WhenIOExceptionOccursReadingFile() throws IOException {
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .storageUsed(0)
                .storageLimit(10000L)
                .build();

        // MockMultipartFile can't simulate an IOException on getBytes()
        MultipartFile file = mock(MultipartFile.class);
        when(file.getSize()).thenReturn(100L);
        when(file.getBytes()).thenThrow(new IOException("Disk read error"));

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                fileService.uploadFile(file, null, 1L)
        );

        assertEquals("Failed to read file", ex.getMessage());
        assertInstanceOf(IOException.class, ex.getCause());

        verify(userRepository).findById(1L);
        verify(fileRepository, never()).save(any(FileEntity.class));
        verify(storageService, never()).storeBytes(any(byte[].class), anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    public void renameFile_ShouldRenameSuccessfully() {
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .build();

        FileEntity existingFile = FileEntity.builder()
                .id(10L)
                .originalName("old-name.txt")
                .storedName("stored-name.txt")
                .owner(owner)
                .build();

        RenameFileRequest request = new RenameFileRequest();
        request.setName("new-name.txt");

        when(fileRepository.findByIdAndOwnerId(10L, 1L))
                .thenReturn(Optional.of(existingFile));

        when(fileRepository.save(any(FileEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        FileResponse response = fileService.renameFile(10L, request, 1L);

        assertNotNull(response);
        assertEquals("new-name.txt", existingFile.getOriginalName());

        verify(fileRepository).findByIdAndOwnerId(10L, 1L);
        verify(fileRepository).save(existingFile);
    }

    @Test
    void renameFile_ShouldThrowResourceNotFoundException_WhenFileNotFound() {
        RenameFileRequest request = new RenameFileRequest();
        request.setName("new-name.txt");

        when(fileRepository.findByIdAndOwnerId(10L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                fileService.renameFile(10L, request, 1L)
        );

        verify(fileRepository).findByIdAndOwnerId(10L, 1L);
        verify(fileRepository, never()).save(any(FileEntity.class));
    }

    @Test
    void deleteFile_ShouldDeleteFromStorage_WhenNoOtherReferencesExist() {
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .storageUsed(500L)
                .storageLimit(10000L)
                .build();

        FileEntity file = FileEntity.builder()
                .id(10L)
                .originalName("file.txt")
                .storedName("stored-file.txt")
                .size(200L)
                .owner(owner)
                .build();

        when(fileRepository.findByIdAndOwnerId(10L, 1L))
                .thenReturn(Optional.of(file));

        when(fileRepository.countByStoredNameAndIdNot("stored-file.txt", 10L))
                .thenReturn(0L);

        fileService.deleteFile(10L, 1L);

        verify(storageService).delete("stored-file.txt");
        verify(userRepository).save(owner);
        assertEquals(300L, owner.getStorageUsed());
        verify(fileRepository).delete(file);
    }

    @Test
    void deleteFile_ShouldNotDeleteFromStorage_WhenOtherReferencesExist() {
        // Arrange: another FileEntity shares the same storedName (deduplicated upload)
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .storageUsed(500L)
                .storageLimit(10000L)
                .build();

        FileEntity file = FileEntity.builder()
                .id(10L)
                .originalName("file.txt")
                .storedName("stored-file.txt")
                .size(200L)
                .owner(owner)
                .build();

        when(fileRepository.findByIdAndOwnerId(10L, 1L))
                .thenReturn(Optional.of(file));

        when(fileRepository.countByStoredNameAndIdNot("stored-file.txt", 10L))
                .thenReturn(1L);

        fileService.deleteFile(10L, 1L);

        verify(storageService, never()).delete(anyString());
        verify(userRepository).save(owner);
        assertEquals(300L, owner.getStorageUsed());
        verify(fileRepository).delete(file);
    }

    @Test
    void deleteFile_ShouldThrowResourceNotFoundException_WhenFileNotFound() {
        when(fileRepository.findByIdAndOwnerId(10L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                fileService.deleteFile(10L, 1L)
        );

        verify(storageService, never()).delete(anyString());
        verify(userRepository, never()).save(any(User.class));
        verify(fileRepository, never()).delete(any(FileEntity.class));
    }


    @Test
    void getFile_ShouldReturnFileResponse_WhenFileExists() {
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .build();

        FileEntity file = FileEntity.builder()
                .id(10L)
                .originalName("report.pdf")
                .storedName("stored-report.pdf")
                .size(1024L)
                .contentType("application/pdf")
                .owner(owner)
                .build();

        when(fileRepository.findByIdAndOwnerId(10L, 1L))
                .thenReturn(Optional.of(file));

        FileResponse response = fileService.getFile(10L, 1L);

        assertNotNull(response);
        verify(fileRepository).findByIdAndOwnerId(10L, 1L);
    }

    @Test
    void getFile_ShouldThrowResourceNotFoundException_WhenFileNotFound() {
        when(fileRepository.findByIdAndOwnerId(10L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                fileService.getFile(10L, 1L)
        );

        verify(fileRepository).findByIdAndOwnerId(10L, 1L);
    }

    @Test
    void getFile_ShouldThrowResourceNotFoundException_WhenFileBelongsToAnotherOwner() {
        // query for fileId owned by a different user returns empty
        // since findByIdAndOwnerId scopes by both fileId and ownerId
        when(fileRepository.findByIdAndOwnerId(10L, 2L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                fileService.getFile(10L, 2L)
        );

        verify(fileRepository).findByIdAndOwnerId(10L, 2L);
    }


    @Test
    void downloadFile_ShouldReturnFileBytes_WhenFileExists() {
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .build();

        FileEntity file = FileEntity.builder()
                .id(10L)
                .originalName("report.pdf")
                .storedName("stored-report.pdf")
                .size(1024L)
                .contentType("application/pdf")
                .owner(owner)
                .build();

        byte[] expectedBytes = "PDF content bytes".getBytes();

        when(fileRepository.findByIdAndOwnerId(10L, 1L))
                .thenReturn(Optional.of(file));

        when(storageService.retrieve("stored-report.pdf"))
                .thenReturn(expectedBytes);

        byte[] actualBytes = fileService.downloadFile(10L, 1L);

        assertArrayEquals(expectedBytes, actualBytes);
        verify(fileRepository).findByIdAndOwnerId(10L, 1L);
        verify(storageService).retrieve("stored-report.pdf");
    }

    @Test
    void downloadFile_ShouldThrowResourceNotFoundException_WhenFileNotFound() {
        when(fileRepository.findByIdAndOwnerId(10L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                fileService.downloadFile(10L, 1L)
        );

        verify(fileRepository).findByIdAndOwnerId(10L, 1L);
        verify(storageService, never()).retrieve(anyString());
    }
}
