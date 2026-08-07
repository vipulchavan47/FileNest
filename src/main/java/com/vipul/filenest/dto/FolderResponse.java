package com.vipul.filenest.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FolderResponse {

    private Long id;
    private String name;
    private Long parentFolderId;
    private Long ownerId;
    private LocalDateTime createdAt;
    private List<FolderResponse> subFolders;
    private List<FileResponse> files;
}
