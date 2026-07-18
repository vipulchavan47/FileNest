package com.vipul.filenest.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShareLinkResponse {

    private Long id;
    private String token;
    private Long fileId;
    private String fileName;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
    private boolean active;
}
