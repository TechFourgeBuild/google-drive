package com.googledrive.searchservice.service;

import com.googledrive.searchservice.client.FileClient;
import com.googledrive.searchservice.client.FolderClient;
import com.googledrive.searchservice.dto.FileResult;
import com.googledrive.searchservice.dto.FolderResult;
import com.googledrive.searchservice.dto.SearchResponse;
import com.googledrive.searchservice.exception.ServiceUnavailableException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {

    private final FileClient fileClient;
    private final FolderClient folderClient;

    public SearchResponse search(String q, Long userId,String role) {
        List<FileResult> files = List.of();
        List<FolderResult> folders = List.of();
        boolean filesAvailable = true;
        boolean foldersAvailable = true;

        try {
            List<FileResult> result = fileClient.search(q, userId, role);
            if(result != null) files = result;
        } catch (Exception e) {
            filesAvailable = false;
            log.warn("file-service search failed: {}",e);
        }

        try {
            List<FolderResult> result = folderClient.search(q, userId, role);
            if(result != null) folders = result;
        } catch (Exception e) {
            foldersAvailable = false;
            log.warn("folder-service search failed: {}", e);
        }

        if(!filesAvailable && !foldersAvailable) {
            throw new ServiceUnavailableException("Search is temporarily unavailable. Please try again later");
        }
        return new SearchResponse(q, files, folders, filesAvailable, foldersAvailable);
    }
}
