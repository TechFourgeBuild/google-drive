package com.googledrive.folderservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter @NoArgsConstructor
public class RenameFolderRequest {

    @NotBlank @Size(max = 255)
    private String name;

}
