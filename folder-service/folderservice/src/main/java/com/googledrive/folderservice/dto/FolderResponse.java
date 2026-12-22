package com.googledrive.folderservice.dto;

import com.googledrive.folderservice.entity.FolderEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter @Builder @AllArgsConstructor
public class FolderResponse {
    private Long id;
    private String name;
    private Long parentId;
    private Long ownerId;
    private Instant createdAt;

    public static FolderResponse from(FolderEntity f) {
        return FolderResponse.builder()
                .id(f.getId())
                .name(f.getName())
                .parentId(f.getParentId())
                .ownerId(f.getOwnerId())
                .createdAt(f.getCreatedAt())
                .build();
    }
}