package com.vipul.filenest.service;

import com.vipul.filenest.dto.CreateFolderRequest;
import com.vipul.filenest.dto.FolderResponse;
import com.vipul.filenest.dto.RenameFolderRequest;
import com.vipul.filenest.entity.FileEntity;
import com.vipul.filenest.entity.Folder;
import com.vipul.filenest.entity.User;
import com.vipul.filenest.exception.DuplicateResourceException;
import com.vipul.filenest.exception.ResourceNotFoundException;
import com.vipul.filenest.exception.UnauthorizedAccessException;
import com.vipul.filenest.repository.FolderRepository;
import com.vipul.filenest.repository.UserRepository;
import com.vipul.filenest.service.impl.FolderServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class FolderServiceTest {

    @Mock
    private FolderRepository folderRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private FileService fileService;

    @InjectMocks
    private FolderServiceImpl folderService;

    @Test
    public void createFolder_ShouldCreateFolderSuccessfully() {
        // Arrange
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));

        when(folderRepository.existsByOwnerIdAndParentFolderIdAndName(1L,null,"Documents"))
                .thenReturn(false);

        Folder savedFolder = Folder.builder().id(1L).name("Documents").owner(owner).parentFolder(null).build();

        when(folderRepository.save(any(Folder.class))).thenReturn(savedFolder);

        CreateFolderRequest request = CreateFolderRequest.builder()
                .name("Documents")
                .parentFolderId(null)
                .build();

        // Act
        FolderResponse folderResponse = folderService.createFolder(request,1L);

        //Assert
        assertNotNull(folderResponse);
        assertEquals(1l, folderResponse.getId());
        assertEquals("Documents",folderResponse.getName());

        verify(userRepository).findById(1L);
        verify(folderRepository).existsByOwnerIdAndParentFolderIdAndName(1L,null,"Documents");
        verify(folderRepository).save(any(Folder.class));

    }

    @Test
    void createFolder_ShouldThrowResourceNotFoundException_WhenOwnerNotFound() {

        // Arrange
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        // Act and assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> folderService.createFolder(
                        CreateFolderRequest.builder()
                                .name("Documents")
                                .parentFolderId(null)
                                .build(),
                        1L)
        );

        verify(userRepository).findById(1L);
        verifyNoInteractions(folderRepository);
    }

    @Test
    void createFolder_ShouldThrowResourceNotFoundException_WhenParentFolderNotFound(){
        when(folderRepository.findById(1L)).thenReturn(Optional.empty());
        when(userRepository.findById(1L)).
                thenReturn(Optional.of(User.builder()
                        .id(1L)
                        .username("testuser")
                        .build()));

        assertThrows(
                ResourceNotFoundException.class,
                () -> folderService.createFolder(
                        CreateFolderRequest.builder()
                                .name("Documents")
                                .parentFolderId(1L)
                                .build(),
                        1L)
        );

        verify(userRepository).findById(1L);
        verify(folderRepository).findById(1L);
        verify(folderRepository, never()).save(any(Folder.class));
    }

    @Test
    void createFolder_ShouldThrowUnauthorizedAccessException_WhenParentFolderBelongsToAnotherUser() {
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .build();

        User anotherUser = User.builder()
                .id(2L)
                .username("anotheruser")
                .build();

        Folder parentFolder = Folder.builder()
                .id(3L)
                .name("Projects")
                .owner(anotherUser)
                .build();

        CreateFolderRequest request = CreateFolderRequest.builder()
                .name("Documents")
                .parentFolderId(3L)
                .build();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        when(folderRepository.findById(3L))
                .thenReturn(Optional.of(parentFolder));

        assertThrows(
                UnauthorizedAccessException.class,
                () -> folderService.createFolder(request, 1L)
        );

        verify(userRepository).findById(1L);
        verify(folderRepository).findById(3L);

        verify(folderRepository, never())
                .existsByOwnerIdAndParentFolderIdAndName(anyLong(), any(), anyString());

        verify(folderRepository, never()).save(any(Folder.class));
    }

    @Test
    void getFolder_ShouldReturnFolderSuccessfully() {
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .build();

        Folder folder = Folder.builder()
                .id(2L)
                .name("Documents")
                .owner(owner)
                .build();

        when(folderRepository.findByIdAndOwnerId(2L, 1L))
                .thenReturn(Optional.of(folder));

        FolderResponse response = folderService.getFolder(2L, 1L);

        assertNotNull(response);
        assertEquals(2L, response.getId());
        assertEquals("Documents", response.getName());

        verify(folderRepository).findByIdAndOwnerId(2L, 1L);
    }

    @Test
    void getFolder_ShouldThrowResourceNotFoundException_WhenFolderNotFound(){
        when(folderRepository.findByIdAndOwnerId(2L, 1L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> folderService.getFolder(2L, 1L)
        );

        verify(folderRepository).findByIdAndOwnerId(2L, 1L);
    }

    @Test
    public void deleteFolder_ShouldDeleteFolder(){
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .build();

        Folder folder = Folder.builder()
                .id(2L)
                .name("Documents")
                .owner(owner)
                .build();

        when(folderRepository.findByIdAndOwnerId(2L, 1L)).thenReturn(Optional.of(folder));

        folderService.deleteFolder(2L, 1L);

        verify(folderRepository).findByIdAndOwnerId(2L, 1L);
        verify(folderRepository).delete(folder);
    }


    @Test
    void deleteFolder_ShouldDeleteFilesInsideFolder() {
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .build();

        FileEntity file1 = FileEntity.builder()
                .id(10L)
                .build();

        FileEntity file2 = FileEntity.builder()
                .id(11L)
                .build();

        Folder folder = Folder.builder()
                .id(2L)
                .name("Documents")
                .owner(owner)
                .files(Set.of(file1, file2))
                .build();

        when(folderRepository.findByIdAndOwnerId(2L, 1L))
                .thenReturn(Optional.of(folder));

        folderService.deleteFolder(2L, 1L);

        verify(fileService).deleteFile(10L, 1L);
        verify(fileService).deleteFile(11L, 1L);

        verify(folderRepository).delete(folder);
    }

    @Test
    void deleteFolder_ShouldThrowResourceNotFoundException_WhenFolderNotFound(){
        when(folderRepository.findByIdAndOwnerId(2L, 1L)).thenReturn(Optional.empty());

        // assert and act (call method)
        assertThrows(
                ResourceNotFoundException.class,
                () -> folderService.deleteFolder(2L, 1L)
        );

        verify(folderRepository).findByIdAndOwnerId(2L, 1L);
        verify(folderRepository, never()).delete(any(Folder.class));
    }


    @Test
    void deleteFolder_ShouldDeleteFolderAndSubFolder() {
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .build();

        Folder subFolder = Folder.builder()
                .id(3L)
                .name("Projects")
                .owner(owner)
                .build();

        Folder folder = Folder.builder()
                .id(2L)
                .name("Documents")
                .owner(owner)
                .subFolders(Set.of(subFolder))
                .build();

        when(folderRepository.findByIdAndOwnerId(2L, 1L))
                .thenReturn(Optional.of(folder));

        when(folderRepository.findById(3L))
                .thenReturn(Optional.of(subFolder));

        folderService.deleteFolder(2L, 1L);

        verify(folderRepository).findByIdAndOwnerId(2L, 1L);
        verify(folderRepository).findById(3L);

        verify(folderRepository).delete(subFolder);
        verify(folderRepository).delete(folder);
    }

    @Test
    void getRootFolders_ShouldReturnRootFoldersSuccessfully() {
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .build();

        Folder folder1 = Folder.builder()
                .id(2L)
                .name("Documents")
                .owner(owner)
                .build();

        Folder folder2 = Folder.builder()
                .id(3L)
                .name("Pictures")
                .owner(owner)
                .build();

        when(folderRepository.findByOwnerIdAndParentFolderId(1L, null))
                .thenReturn(List.of(folder1, folder2));


        List<FolderResponse> response = folderService.getRootFolders(1L);

        assertNotNull(response);
        assertEquals(2, response.size());
        assertEquals(2L, response.get(0).getId());
        assertEquals("Documents", response.get(0).getName());
        assertEquals(3L, response.get(1).getId());
        assertEquals("Pictures", response.get(1).getName());

        verify(folderRepository)
                .findByOwnerIdAndParentFolderId(1L, null);
    }

    @Test
    void getRootFolders_ShouldReturnEmptyList_WhenNoRootFoldersExist() {

        when(folderRepository.findByOwnerIdAndParentFolderId(1L, null))
                .thenReturn(List.of());

        List<FolderResponse> response = folderService.getRootFolders(1L);

        assertNotNull(response);
        assertTrue(response.isEmpty());

        verify(folderRepository)
                .findByOwnerIdAndParentFolderId(1L, null);
    }

    @Test
    void renameFolder_ShouldRenameFolderSuccessfully() {
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .build();

        Folder parentFolder = Folder.builder()
                .id(3L)
                .name("Projects")
                .owner(owner)
                .build();

        Folder folder = Folder.builder()
                .id(2L)
                .name("Documents")
                .owner(owner)
                .parentFolder(parentFolder)
                .build();

        RenameFolderRequest request = RenameFolderRequest.builder()
                .name("Docs")
                .build();

        when(folderRepository.findByIdAndOwnerId(2L, 1L))
                .thenReturn(Optional.of(folder));

        when(folderRepository.existsByOwnerIdAndParentFolderIdAndName(
                1L, 3L, "Docs"))
                .thenReturn(false);

        when(folderRepository.save(any(Folder.class)))
                .thenReturn(folder);

        FolderResponse response = folderService.renameFolder(2L, request, 1L);

        // Assert
        assertNotNull(response);
        assertEquals(2L, response.getId());
        assertEquals("Docs", response.getName());

        verify(folderRepository).findByIdAndOwnerId(2L, 1L);

        verify(folderRepository).existsByOwnerIdAndParentFolderIdAndName(1L, 3L, "Docs");

        ArgumentCaptor<Folder> captor = ArgumentCaptor.forClass(Folder.class);
        verify(folderRepository).save(captor.capture());
        assertEquals("Docs", captor.getValue().getName());
    }

    @Test
    void renameFolder_ShouldThrowResourceNotFoundException_WhenFolderNotFound() {
        RenameFolderRequest request = RenameFolderRequest.builder()
                .name("Docs")
                .build();

        when(folderRepository.findByIdAndOwnerId(2L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> folderService.renameFolder(2L, request, 1L)
        );

        verify(folderRepository).findByIdAndOwnerId(2L, 1L);
        verify(folderRepository, never()).save(any(Folder.class));
    }

    @Test
    void renameFolder_ShouldThrowDuplicateResourceException_WhenNameAlreadyExists() {
        User owner = User.builder()
                .id(1L)
                .username("testuser")
                .build();

        Folder parentFolder = Folder.builder()
                .id(3L)
                .name("Projects")
                .owner(owner)
                .build();

        Folder folder = Folder.builder()
                .id(2L)
                .name("Documents")
                .owner(owner)
                .parentFolder(parentFolder)
                .build();

        RenameFolderRequest request = RenameFolderRequest.builder()
                .name("Docs")
                .build();

        when(folderRepository.findByIdAndOwnerId(2L, 1L))
                .thenReturn(Optional.of(folder));

        when(folderRepository.existsByOwnerIdAndParentFolderIdAndName(
                1L, 3L, "Docs"))
                .thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> folderService.renameFolder(2L, request, 1L)
        );

        verify(folderRepository).findByIdAndOwnerId(2L, 1L);
        verify(folderRepository).existsByOwnerIdAndParentFolderIdAndName(1L, 3L, "Docs");
        verify(folderRepository, never()).save(any(Folder.class));
    }
}
