package com.googledrive.fileservice.dto;

import com.googledrive.fileservice.entity.FileEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.core.io.Resource;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Getter
public class FileDownload {

    private FileEntity metadata;
    private Resource resource;

}
