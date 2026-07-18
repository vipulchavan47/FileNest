package com.vipul.filenest.controller;

import com.vipul.filenest.dto.ShareLinkResponse;
import com.vipul.filenest.entity.FileEntity;
import com.vipul.filenest.security.UserPrincipal;
import com.vipul.filenest.service.ShareService;
import com.vipul.filenest.service.StorageService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping
public class ShareController {

    private final ShareService shareService;
    private final StorageService storageService;

    public ShareController(ShareService shareService, StorageService storageService) {
        this.shareService = shareService;
        this.storageService = storageService;
    }

    @PostMapping("/files/{id}/share")
    public ResponseEntity<ShareLinkResponse> createShareLink(
            @PathVariable("id") Long fileId,
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(value = "expiresInHours", defaultValue = "24") int expiresInHours) {

        LocalDateTime expiresAt = LocalDateTime.now().plusHours(expiresInHours);
        return ResponseEntity.ok(shareService.createShareLink(fileId, principal.getId(), expiresAt));
    }

    @GetMapping("/share/{token}")
    public ResponseEntity<byte[]> downloadSharedFile(@PathVariable String token) {
        FileEntity file = shareService.getFileByToken(token);
        byte[] content = storageService.retrieve(file.getStoredName());

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.getOriginalName() + "\"")
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .body(content);
    }
}
