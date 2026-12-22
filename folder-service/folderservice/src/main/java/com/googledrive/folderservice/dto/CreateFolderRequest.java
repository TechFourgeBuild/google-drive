package com.googledrive.folderservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter @NoArgsConstructor
public class CreateFolderRequest {

    @NotBlank @Size(max=2555)
    private String name;

    @Positive
    private Long parentId;     // optional
}
