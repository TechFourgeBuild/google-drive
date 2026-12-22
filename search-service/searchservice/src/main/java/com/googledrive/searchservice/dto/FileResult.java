package com.googledrive.searchservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Setter @Getter @NoArgsConstructor
public class FileResult {

    private Long id;
    private String name;
    private Long size;
    private String contentType;
    private Long folderId;
    private Long ownerId;
    private Instant createdAt;

}
