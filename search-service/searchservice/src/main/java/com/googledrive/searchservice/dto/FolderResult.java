package com.googledrive.searchservice.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Setter @Getter @NoArgsConstructor
public class FolderResult {

    private Long id;
    private String name;
    private Long parentId;
    private Long ownerId;
    private Instant createdAt;

}
