package com.googledrive.searchservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter @AllArgsConstructor
public class SearchResponse {

    private String query;
    private List<FileResult> files;
    private List<FolderResult> folders;
    private boolean filesAvailable;
    private boolean foldersAvailable;

}
