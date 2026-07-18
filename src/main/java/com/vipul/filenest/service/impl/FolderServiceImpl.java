package com.vipul.filenest.service.impl;

import com.vipul.filenest.dto.CreateFolderRequest;
import com.vipul.filenest.dto.FolderResponse;
import com.vipul.filenest.dto.RenameFolderRequest;
import com.vipul.filenest.entity.Folder;
import com.vipul.filenest.entity.User;
import com.vipul.filenest.exception.DuplicateResourceException;
import com.vipul.filenest.exception.ResourceNotFoundException;
import com.vipul.filenest.exception.UnauthorizedAccessException;
import com.vipul.filenest.mapper.EntityMapper;
import com.vipul.filenest.repository.FolderRepository;
import com.vipul.filenest.repository.UserRepository;
import com.vipul.filenest.service.FolderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class FolderServiceImpl implements FolderService {

    private final FolderRepository folderRepository;
    private final UserRepository userRepository;

    public FolderServiceImpl(FolderRepository folderRepository, UserRepository userRepository) {
        this.folderRepository = folderRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public FolderResponse createFolder(CreateFolderRequest request, Long ownerId) {
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Folder parentFolder = null;
        Long parentId = request.getParentFolderId();

        if (parentId != null) {
            parentFolder = folderRepository.findById(parentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Parent folder not found"));

            if (!parentFolder.getOwner().getId().equals(ownerId)) {
                throw new UnauthorizedAccessException("You do not own this folder");
            }
        }

        boolean exists = folderRepository.existsByOwnerIdAndParentFolderIdAndName(
                ownerId, parentId, request.getName());
        if (exists) {
            throw new DuplicateResourceException("Folder with this name already exists here");
        }

        Folder folder = Folder.builder()
                .name(request.getName())
                .owner(owner)
                .parentFolder(parentFolder)
                .build();

        return EntityMapper.toFolderResponse(folderRepository.save(folder));
    }

    @Override
    @Transactional(readOnly = true)
    public FolderResponse getFolder(Long folderId, Long ownerId) {
        Folder folder = folderRepository.findByIdAndOwnerId(folderId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));
        return EntityMapper.toFolderResponse(folder);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FolderResponse> getRootFolders(Long ownerId) {
        return folderRepository.findByOwnerIdAndParentFolderId(ownerId, null)
                .stream()
                .map(EntityMapper::toFolderResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public FolderResponse renameFolder(Long folderId, RenameFolderRequest request, Long ownerId) {
        Folder folder = folderRepository.findByIdAndOwnerId(folderId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));

        boolean exists = folderRepository.existsByOwnerIdAndParentFolderIdAndName(
                ownerId, folder.getParentFolder() != null ? folder.getParentFolder().getId() : null, request.getName());
        if (exists) {
            throw new DuplicateResourceException("Folder with this name already exists here");
        }

        folder.setName(request.getName());
        return EntityMapper.toFolderResponse(folderRepository.save(folder));
    }

    @Override
    @Transactional
    public void deleteFolder(Long folderId, Long ownerId) {
        Folder folder = folderRepository.findByIdAndOwnerId(folderId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Folder not found"));
        folderRepository.delete(folder);
    }
}
