package com.vipul.filenest.service.impl;

import com.vipul.filenest.dto.FileResponse;
import com.vipul.filenest.dto.RenameFileRequest;
import com.vipul.filenest.dto.UploadResponse;
import com.vipul.filenest.entity.FileEntity;
import com.vipul.filenest.entity.Folder;
import com.vipul.filenest.entity.User;
import com.vipul.filenest.exception.ResourceNotFoundException;
import com.vipul.filenest.exception.StorageQuotaExceededException;
import com.vipul.filenest.exception.UnauthorizedAccessException;
import com.vipul.filenest.mapper.EntityMapper;
import com.vipul.filenest.repository.FileRepository;
import com.vipul.filenest.repository.FolderRepository;
import com.vipul.filenest.repository.UserRepository;
import com.vipul.filenest.service.FileService;
import com.vipul.filenest.service.StorageService;
import com.vipul.filenest.util.StorageUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class FileServiceImpl implements FileService {

    private final FileRepository fileRepository;
    private final FolderRepository folderRepository;
    private final UserRepository userRepository;
    private final StorageService storageService;

    @Value("${storage.max-file-size}")
    private long maxFileSize;

    public FileServiceImpl(FileRepository fileRepository, FolderRepository folderRepository,
                           UserRepository userRepository, StorageService storageService) {
        this.fileRepository = fileRepository;
        this.folderRepository = folderRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;
    }

    @Override
    @Transactional
    public UploadResponse uploadFile(MultipartFile file, Long folderId, Long ownerId) {
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (file.getSize() > maxFileSize) {
            throw new StorageQuotaExceededException("File size exceeds the limit of " + (maxFileSize / 1024 / 1024) + "MB");
        }

        Folder folder = null;
        if (folderId != null) {
            folder = folderRepository.findByIdAndOwnerId(folderId, ownerId)
                    .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));
        }

        byte[] fileBytes;
        try {
            fileBytes = file.getBytes();
        } catch (IOException e) {
            throw new RuntimeException("Failed to read file", e);
        }

        if (owner.getStorageUsed() + file.getSize() > owner.getStorageLimit()) {
            throw new StorageQuotaExceededException("Storage quota exceeded");
        }

        String checksum = computeChecksum(fileBytes);
        Optional<FileEntity> existingFile = fileRepository.findFirstByChecksumOrderByIdAsc(checksum);

        String storedName;
        boolean deduplicated;

        if (existingFile.isPresent()) {
            storedName = existingFile.get().getStoredName();
            deduplicated = true;
        } else {
            storedName = StorageUtil.generateStoredName(file.getOriginalFilename());
            storageService.storeBytes(fileBytes, storedName);
            deduplicated = false;
        }

        FileEntity fileEntity = FileEntity.builder()
                .originalName(file.getOriginalFilename())
                .storedName(storedName)
                .size(file.getSize())
                .contentType(file.getContentType())
                .checksum(checksum)
                .owner(owner)
                .folder(folder)
                .build();

        fileEntity = fileRepository.save(fileEntity);

        owner.setStorageUsed(owner.getStorageUsed() + file.getSize());
        userRepository.save(owner);

        return EntityMapper.toUploadResponse(fileEntity, deduplicated);
    }

    @Override
    @Transactional(readOnly = true)
    public FileResponse getFile(Long fileId, Long ownerId) {
        FileEntity file = fileRepository.findByIdAndOwnerId(fileId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));
        return EntityMapper.toFileResponse(file);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] downloadFile(Long fileId, Long ownerId) {
        FileEntity file = fileRepository.findByIdAndOwnerId(fileId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));
        return storageService.retrieve(file.getStoredName());
    }

    @Override
    @Transactional
    public FileResponse renameFile(Long fileId, RenameFileRequest request, Long ownerId) {
        FileEntity file = fileRepository.findByIdAndOwnerId(fileId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));
        file.setOriginalName(request.getName());
        return EntityMapper.toFileResponse(fileRepository.save(file));
    }

    @Override
    @Transactional
    public void deleteFile(Long fileId, Long ownerId) {
        FileEntity file = fileRepository.findByIdAndOwnerId(fileId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));

        long referenceCount = fileRepository.countByStoredNameAndIdNot(file.getStoredName(), file.getId());
        if (referenceCount == 0) {
            storageService.delete(file.getStoredName());
        }

        User owner = file.getOwner();
        owner.setStorageUsed(owner.getStorageUsed() - file.getSize());
        userRepository.save(owner);

        fileRepository.delete(file);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FileResponse> getRootFiles(Long ownerId) {
        return fileRepository.findByOwnerIdAndFolderId(ownerId, null)
                .stream()
                .map(EntityMapper::toFileResponse)
                .collect(Collectors.toList());
    }

    private String computeChecksum(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data);
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }
}
