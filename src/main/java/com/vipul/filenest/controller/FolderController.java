package com.vipul.filenest.controller;

import com.vipul.filenest.dto.CreateFolderRequest;
import com.vipul.filenest.dto.FolderResponse;
import com.vipul.filenest.dto.RenameFolderRequest;
import com.vipul.filenest.security.UserPrincipal;
import com.vipul.filenest.service.FolderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/folders")
public class FolderController {

    private final FolderService folderService;

    public FolderController(FolderService folderService) {
        this.folderService = folderService;
    }

    @PostMapping
    public ResponseEntity<FolderResponse> createFolder(@Valid @RequestBody CreateFolderRequest request,
                                                       @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(folderService.createFolder(request, principal.getId()));
    }

    @GetMapping
    public ResponseEntity<List<FolderResponse>> getRootFolders(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(folderService.getRootFolders(principal.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<FolderResponse> getFolder(@PathVariable Long id,
                                                    @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(folderService.getFolder(id, principal.getId()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<FolderResponse> renameFolder(@PathVariable Long id,
                                                       @Valid @RequestBody RenameFolderRequest request,
                                                       @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(folderService.renameFolder(id, request, principal.getId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFolder(@PathVariable Long id,
                                             @AuthenticationPrincipal UserPrincipal principal) {
        folderService.deleteFolder(id, principal.getId());
        return ResponseEntity.noContent().build();
    }
}
