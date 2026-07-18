package com.vipul.filenest.service;

import com.vipul.filenest.dto.FileResponse;
import com.vipul.filenest.dto.RenameFileRequest;
import com.vipul.filenest.dto.UploadResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface FileService {
    UploadResponse uploadFile(MultipartFile file, Long folderId, Long ownerId);
    FileResponse getFile(Long fileId, Long ownerId);
    byte[] downloadFile(Long fileId, Long ownerId);
    FileResponse renameFile(Long fileId, RenameFileRequest request, Long ownerId);
    void deleteFile(Long fileId, Long ownerId);
    List<FileResponse> getRootFiles(Long ownerId);
}
