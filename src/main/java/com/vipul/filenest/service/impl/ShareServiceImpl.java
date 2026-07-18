package com.vipul.filenest.service.impl;

import com.vipul.filenest.dto.ShareLinkResponse;
import com.vipul.filenest.entity.FileEntity;
import com.vipul.filenest.entity.ShareLink;
import com.vipul.filenest.exception.ResourceNotFoundException;
import com.vipul.filenest.mapper.EntityMapper;
import com.vipul.filenest.repository.FileRepository;
import com.vipul.filenest.repository.ShareLinkRepository;
import com.vipul.filenest.service.ShareService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class ShareServiceImpl implements ShareService {

    private final ShareLinkRepository shareLinkRepository;
    private final FileRepository fileRepository;

    public ShareServiceImpl(ShareLinkRepository shareLinkRepository, FileRepository fileRepository) {
        this.shareLinkRepository = shareLinkRepository;
        this.fileRepository = fileRepository;
    }

    @Override
    @Transactional
    public ShareLinkResponse createShareLink(Long fileId, Long ownerId, LocalDateTime expiresAt) {
        FileEntity file = fileRepository.findByIdAndOwnerId(fileId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));

        ShareLink shareLink = ShareLink.builder()
                .token(UUID.randomUUID().toString())
                .file(file)
                .expiresAt(expiresAt)
                .active(true)
                .build();

        return EntityMapper.toShareLinkResponse(shareLinkRepository.save(shareLink));
    }

    @Override
    @Transactional(readOnly = true)
    public FileEntity getFileByToken(String token) {
        ShareLink shareLink = shareLinkRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Share link not found"));

        if (!shareLink.isActive()) {
            throw new ResourceNotFoundException("Share link is no longer active");
        }

        if (shareLink.getExpiresAt() != null && shareLink.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ResourceNotFoundException("Share link has expired");
        }

        return shareLink.getFile();
    }
}
