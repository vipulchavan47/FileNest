package com.vipul.filenest.service;

import com.vipul.filenest.dto.ShareLinkResponse;
import com.vipul.filenest.entity.FileEntity;
import com.vipul.filenest.entity.ShareLink;
import com.vipul.filenest.entity.User;
import com.vipul.filenest.exception.ResourceNotFoundException;
import com.vipul.filenest.repository.FileRepository;
import com.vipul.filenest.repository.ShareLinkRepository;
import com.vipul.filenest.service.impl.ShareServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ShareServiceTest {

    @Mock
    ShareLinkRepository shareLinkRepository;

    @Mock
    FileRepository fileRepository;

    @InjectMocks
    ShareServiceImpl shareService;

    @Test
    void createShareLink_ShouldReturnShareLinkResponse_WhenExpiryProvided() {
        User owner = User.builder().id(1L).build();

        FileEntity file = FileEntity.builder()
                .id(1L)
                .owner(owner)
                .build();

        LocalDateTime expiresAt = LocalDateTime.now().plusDays(7);

        when(fileRepository.findByIdAndOwnerId(1L, 1L))
                .thenReturn(Optional.of(file));

        when(shareLinkRepository.save(any(ShareLink.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ShareLinkResponse response = shareService.createShareLink(1L, 1L, expiresAt);

        assertNotNull(response);

        verify(fileRepository).findByIdAndOwnerId(1L, 1L);

        ArgumentCaptor<ShareLink> captor = ArgumentCaptor.forClass(ShareLink.class);
        verify(shareLinkRepository).save(captor.capture());

        ShareLink savedLink = captor.getValue();
        assertEquals(file, savedLink.getFile());
        assertEquals(expiresAt, savedLink.getExpiresAt());
        assertTrue(savedLink.isActive());
        assertNotNull(savedLink.getToken());
    }

    @Test
    void createShareLink_ShouldReturnShareLinkResponse_WhenExpiryIsNull() {
        User owner = User.builder().id(1L).build();

        FileEntity file = FileEntity.builder()
                .id(1L)
                .owner(owner)
                .build();

        when(fileRepository.findByIdAndOwnerId(1L, 1L))
                .thenReturn(Optional.of(file));

        when(shareLinkRepository.save(any(ShareLink.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ShareLinkResponse response = shareService.createShareLink(1L, 1L, null);

        assertNotNull(response);

        verify(fileRepository).findByIdAndOwnerId(1L, 1L);

        ArgumentCaptor<ShareLink> captor = ArgumentCaptor.forClass(ShareLink.class);
        verify(shareLinkRepository).save(captor.capture());

        ShareLink savedLink = captor.getValue();
        assertNull(savedLink.getExpiresAt());
        assertTrue(savedLink.isActive());
    }

    @Test
    void createShareLink_ShouldThrowResourceNotFoundException_WhenFileNotFound() {
        when(fileRepository.findByIdAndOwnerId(1L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                shareService.createShareLink(1L, 1L, null)
        );

        verify(fileRepository).findByIdAndOwnerId(1L, 1L);
        verify(shareLinkRepository, never()).save(any(ShareLink.class));
    }

    @Test
    void getFileByToken_ShouldReturnFileEntity_WhenLinkIsActiveAndNotExpired() {
        FileEntity file = FileEntity.builder().id(1L).build();

        ShareLink shareLink = ShareLink.builder()
                .token("valid-token")
                .file(file)
                .active(true)
                .expiresAt(LocalDateTime.now().plusDays(1))
                .build();

        when(shareLinkRepository.findByToken("valid-token"))
                .thenReturn(Optional.of(shareLink));

        FileEntity result = shareService.getFileByToken("valid-token");

        assertEquals(file, result);
        verify(shareLinkRepository).findByToken("valid-token");
    }

    @Test
    void getFileByToken_ShouldReturnFileEntity_WhenExpiresAtIsNull() {
        // a link with no expiry should never be treated as expired
        FileEntity file = FileEntity.builder().id(1L).build();

        ShareLink shareLink = ShareLink.builder()
                .token("no-expiry-token")
                .file(file)
                .active(true)
                .expiresAt(null)
                .build();

        when(shareLinkRepository.findByToken("no-expiry-token"))
                .thenReturn(Optional.of(shareLink));

        FileEntity result = shareService.getFileByToken("no-expiry-token");

        assertEquals(file, result);
    }

    @Test
    void getFileByToken_ShouldThrowResourceNotFoundException_WhenTokenNotFound() {
        when(shareLinkRepository.findByToken("missing-token"))
                .thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () ->
                shareService.getFileByToken("missing-token")
        );

        assertEquals("Share link not found", ex.getMessage());
        verify(shareLinkRepository).findByToken("missing-token");
    }

    @Test
    void getFileByToken_ShouldThrowResourceNotFoundException_WhenLinkIsInactive() {
        ShareLink shareLink = ShareLink.builder()
                .token("inactive-token")
                .file(FileEntity.builder().id(1L).build())
                .active(false)
                .expiresAt(LocalDateTime.now().plusDays(1))
                .build();

        when(shareLinkRepository.findByToken("inactive-token"))
                .thenReturn(Optional.of(shareLink));

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () ->
                shareService.getFileByToken("inactive-token")
        );

        assertEquals("Share link is no longer active", ex.getMessage());
    }

    @Test
    void getFileByToken_ShouldThrowResourceNotFoundException_WhenLinkHasExpired() {
        ShareLink shareLink = ShareLink.builder()
                .token("expired-token")
                .file(FileEntity.builder().id(1L).build())
                .active(true)
                .expiresAt(LocalDateTime.now().minusDays(1))
                .build();

        when(shareLinkRepository.findByToken("expired-token"))
                .thenReturn(Optional.of(shareLink));

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () ->
                shareService.getFileByToken("expired-token")
        );

        assertEquals("Share link has expired", ex.getMessage());
    }
}