package com.googledrive.folderservice.controller;

import com.googledrive.folderservice.dto.CreateFolderRequest;
import com.googledrive.folderservice.dto.FolderResponse;
import com.googledrive.folderservice.dto.RenameFolderRequest;
import com.googledrive.folderservice.entity.FolderEntity;
import com.googledrive.folderservice.service.FolderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/folders")
@RequiredArgsConstructor
public class FolderController {

    private final FolderService folderService;

    @PostMapping
    public ResponseEntity<FolderResponse> create(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody CreateFolderRequest request
            )
    {
        FolderEntity saved = folderService.create(request.getName(), request.getParentId(), userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(FolderResponse.from(saved));
    }

    @GetMapping
    public List<FolderResponse> list(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role,
            @RequestParam(value = "parentId", required = false) Long parentId
    )
    {
        return folderService.list(parentId, userId, isAdmin(role))
                .stream().map(FolderResponse::from).toList();
    }

    @GetMapping("/{id}")
    public FolderResponse get(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role
    )
    {
        return FolderResponse.from(folderService.get(id, userId, isAdmin(role)));
    }

    @PutMapping("/{id}")
    public FolderResponse rename(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role,
            @Valid @RequestBody RenameFolderRequest request
            )
    {
        return FolderResponse.from(folderService.rename(id,request.getName(), userId, isAdmin(role)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role
    )
    {
        folderService.delete(id, userId, isAdmin(role));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    public List<FolderResponse> search(
            @RequestParam("q") @NotBlank @Size(max = 100) String q,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role
    ) {
         return folderService.search(q,userId,isAdmin(role))
                 .stream().map(FolderResponse::from).toList();
    }

    private boolean isAdmin(String role) {
        return "ADMIN".equalsIgnoreCase(role);
    }
}

