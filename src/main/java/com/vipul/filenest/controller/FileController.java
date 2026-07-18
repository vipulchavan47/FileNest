package com.vipul.filenest.controller;

import com.vipul.filenest.dto.FileResponse;
import com.vipul.filenest.dto.RenameFileRequest;
import com.vipul.filenest.dto.UploadResponse;
import com.vipul.filenest.security.UserPrincipal;
import com.vipul.filenest.service.FileService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/files")
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }


    @PostMapping(
            value = "/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<UploadResponse> uploadFile(
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "folderId", required = false) Long folderId,
            @AuthenticationPrincipal UserPrincipal principal) {

        return ResponseEntity.ok(
                fileService.uploadFile(file, folderId, principal.getId())
        );
    }


    @GetMapping
    public ResponseEntity<List<FileResponse>> getRootFiles(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(fileService.getRootFiles(principal.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<FileResponse> getFile(@PathVariable Long id,
                                                @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(fileService.getFile(id, principal.getId()));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadFile(@PathVariable Long id,
                                               @AuthenticationPrincipal UserPrincipal principal) {
        byte[] content = fileService.downloadFile(id, principal.getId());
        FileResponse fileResponse = fileService.getFile(id, principal.getId());

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileResponse.getOriginalName() + "\"")
                .contentType(MediaType.parseMediaType(fileResponse.getContentType()))
                .body(content);
    }

    @PutMapping("/{id}/rename")
    public ResponseEntity<FileResponse> renameFile(@PathVariable Long id,
                                                   @Valid @RequestBody RenameFileRequest request,
                                                   @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(fileService.renameFile(id, request, principal.getId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFile(@PathVariable Long id,
                                           @AuthenticationPrincipal UserPrincipal principal) {
        fileService.deleteFile(id, principal.getId());
        return ResponseEntity.noContent().build();
    }
}
