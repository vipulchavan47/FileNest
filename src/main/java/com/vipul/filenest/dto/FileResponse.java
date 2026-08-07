package com.vipul.filenest.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileResponse {

    private Long id;
    private String originalName;
    private long size;
    private String contentType;
    private String checksum;
    private Long folderId;
    private String folderName;
    private LocalDateTime uploadedAt;
}
