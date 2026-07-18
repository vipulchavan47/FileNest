package com.vipul.filenest.service;

import com.vipul.filenest.dto.CreateFolderRequest;
import com.vipul.filenest.dto.FolderResponse;
import com.vipul.filenest.dto.RenameFolderRequest;

import java.util.List;

public interface FolderService {
    FolderResponse createFolder(CreateFolderRequest request, Long ownerId);
    FolderResponse getFolder(Long folderId, Long ownerId);
    List<FolderResponse> getRootFolders(Long ownerId);
    FolderResponse renameFolder(Long folderId, RenameFolderRequest request, Long ownerId);
    void deleteFolder(Long folderId, Long ownerId);
}
