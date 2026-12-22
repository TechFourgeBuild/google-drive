package com.googledrive.fileservice.controller;

import com.googledrive.fileservice.dto.FileDownload;
import com.googledrive.fileservice.dto.FileResponse;
import com.googledrive.fileservice.entity.FileEntity;
import com.googledrive.fileservice.service.FileService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileResponse> upload(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam("file")MultipartFile file,
            @RequestParam(value="folderId", required = false) @Positive Long folderId
            ) {

        FileEntity saved = fileService.upload(file,folderId, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(FileResponse.from(saved));
    }

    @GetMapping
    public List<FileResponse> list (
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role,
            @RequestParam(value = "folderId", required = false) @Positive Long folderId
    ) {
        return fileService.list(folderId, userId, isAdmin(role))
                .stream().map(FileResponse::from).toList();
    }

    @GetMapping("/{id}")
    public FileResponse metadata(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role
    ) {
        return FileResponse.from(fileService.getMetadata(id, userId, isAdmin(role)));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<?> download(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role
    ) {
        FileDownload d = fileService.download(id,userId,isAdmin(role));
        FileEntity meta = d.getMetadata();

        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(meta.getName(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(mediaType(meta.getContentType()))
                .contentLength(meta.getSize())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(d.getResource());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role
    ) {
        fileService.delete(id,userId,isAdmin(role));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    public List<FileResponse> search(
            @RequestParam("q") @NotBlank @Size(max = 100) String q,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role
    ) {
        return fileService.search(q,userId,isAdmin(role)).stream().map(FileResponse::from).toList();
    }

    private boolean isAdmin(String role) {
        return "ADMIN".equalsIgnoreCase(role);
    }

    private MediaType mediaType(String contentType) {
        try {
            return contentType == null ?
                    MediaType.APPLICATION_OCTET_STREAM
                    : MediaType.parseMediaType(contentType);
        } catch (InvalidMediaTypeException e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}
