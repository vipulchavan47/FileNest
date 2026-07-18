package com.vipul.filenest.service;

import com.vipul.filenest.dto.ShareLinkResponse;
import com.vipul.filenest.entity.FileEntity;

import java.time.LocalDateTime;

public interface ShareService {
    ShareLinkResponse createShareLink(Long fileId, Long ownerId, LocalDateTime expiresAt);
    FileEntity getFileByToken(String token);
}
