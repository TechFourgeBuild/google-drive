package com.googledrive.fileservice.dto;

import com.googledrive.fileservice.entity.FileEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
@AllArgsConstructor
public class FileResponse {

    private Long id;
    private String name;
    private Long size;
    private String contentType;
    private Long folderId;
    private Long ownerId;
    private Instant createdAt;

    public static FileResponse from(FileEntity f) {
        return FileResponse.builder()
                .id(f.getId())
                .name(f.getName())
                .size(f.getSize())
                .contentType(f.getContentType())
                .folderId(f.getFolderId())
                .ownerId(f.getOwnerId())
                .createdAt(f.getCreatedAt())
                .build();
    }

}
