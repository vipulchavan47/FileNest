package com.vipul.filenest.mapper;

import com.vipul.filenest.dto.*;
import com.vipul.filenest.entity.*;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class EntityMapper {

    private EntityMapper() {}

    public static UserResponse toUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getStorageUsed(),
                user.getStorageLimit(),
                user.getCreatedAt()
        );
    }

    public static FolderResponse toFolderResponse(Folder folder) {
        List<FolderResponse> subFolders = folder.getSubFolders() != null
                ? folder.getSubFolders().stream().map(EntityMapper::toFolderResponse).collect(Collectors.toList())
                : Collections.emptyList();

        List<FileResponse> files = folder.getFiles() != null
                ? folder.getFiles().stream().map(EntityMapper::toFileResponse).collect(Collectors.toList())
                : Collections.emptyList();

        return new FolderResponse(
                folder.getId(),
                folder.getName(),
                folder.getParentFolder() != null ? folder.getParentFolder().getId() : null,
                folder.getOwner().getId(),
                folder.getCreatedAt(),
                subFolders,
                files
        );
    }

    public static FileResponse toFileResponse(FileEntity file) {
        return new FileResponse(
                file.getId(),
                file.getOriginalName(),
                file.getSize(),
                file.getContentType(),
                file.getChecksum(),
                file.getFolder() != null ? file.getFolder().getId() : null,
                file.getFolder() != null ? file.getFolder().getName() : null,
                file.getUploadedAt()
        );
    }

    public static UploadResponse toUploadResponse(FileEntity file) {
        return new UploadResponse(
                file.getId(),
                file.getOriginalName(),
                file.getStoredName(),
                file.getSize(),
                file.getContentType(),
                file.getChecksum(),
                file.getFolder() != null ? file.getFolder().getId() : null,
                file.getUploadedAt(),
                false
        );
    }

    public static UploadResponse toUploadResponse(FileEntity file, boolean deduplicated) {
        return new UploadResponse(
                file.getId(),
                file.getOriginalName(),
                file.getStoredName(),
                file.getSize(),
                file.getContentType(),
                file.getChecksum(),
                file.getFolder() != null ? file.getFolder().getId() : null,
                file.getUploadedAt(),
                deduplicated
        );
    }

    public static ShareLinkResponse toShareLinkResponse(ShareLink shareLink) {
        return new ShareLinkResponse(
                shareLink.getId(),
                shareLink.getToken(),
                shareLink.getFile().getId(),
                shareLink.getFile().getOriginalName(),
                shareLink.getExpiresAt(),
                shareLink.getCreatedAt(),
                shareLink.isActive()
        );
    }
}
