package com.vipul.filenest.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UploadResponse {

    private Long id;
    private String originalName;
    private String storedName;
    private long size;
    private String contentType;
    private String checksum;
    private Long folderId;
    private LocalDateTime uploadedAt;
    private boolean deduplicated;
}
