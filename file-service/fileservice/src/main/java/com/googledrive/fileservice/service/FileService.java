package com.googledrive.fileservice.service;

import ch.qos.logback.core.util.StringUtil;
import com.googledrive.fileservice.dto.FileDownload;
import com.googledrive.fileservice.entity.FileEntity;
import com.googledrive.fileservice.exception.BadRequestException;
import com.googledrive.fileservice.exception.NotFoundException;
import com.googledrive.fileservice.repository.FileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FileService {

    private final FileRepository fileRepository;
    private final StorageService storageService;

    // 1. UPLOAD
    public FileEntity upload(MultipartFile file, Long folderId, Long userId) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File is empty");
        }
        String storedName = storageService.store(file); // firstly storing file to disk
        try {
            FileEntity entity = FileEntity.builder()
                    .name(cleanName(file.getOriginalFilename()))
                    .storedName(storedName)
                    .contentType(file.getContentType())
                    .size(file.getSize())
                    .folderId(folderId)
                    .ownerId(userId)      // Getting userId From header, not from fiegn client
                    .build();
            return fileRepository.save(entity);   //  saving file's metadata to DB
        } catch (RuntimeException ex) {
            storageService.delete(storedName); // if DB fail, remove file from disk
            throw ex;
        }
    }

    // 2. LIST
    public List<FileEntity> list(Long folderId, Long userId, boolean isAdmin) {
        if(isAdmin) {
            return folderId == null ?
                    fileRepository.findByFolderIdIsNull():
                    fileRepository.findByFolderId(folderId);
        }
        return folderId==null ? fileRepository.findByOwnerIdAndFolderIdIsNull(userId)
                : fileRepository.findByOwnerIdAndFolderId(userId, folderId);
    }

    // 3. METADATA
    @Transactional(readOnly = true)
    public FileEntity getMetadata(Long id, Long userId, boolean isAdmin) {
        return getAccessible(id, userId, isAdmin);
    }

    // 4. DOWNLOAD
    @Transactional(readOnly = true)
    public FileDownload download(Long id, Long userId, boolean isAdmin) {
        FileEntity file = getAccessible(id, userId, isAdmin);
        return new FileDownload(file, storageService.download(file.getStoredName()));
    }

    // 5. DELETE
    @Transactional
    public void delete(Long id, Long userId, boolean isAdmin) {
        FileEntity file = getAccessible(id, userId, isAdmin);
        fileRepository.delete(file);                   // Firstly Deleting file's metadata from DB
        storageService.delete(file.getStoredName());   // Deleting actual file from  disk
    }

    @Transactional(readOnly = true)
    public List<FileEntity> search(String query, Long userId, boolean isAdmin) {
        String q = query.trim();
        return isAdmin
                ? fileRepository.findByNameContainingIgnoreCase(q)
                : fileRepository.findByOwnerIdAndNameContainingIgnoreCase(userId, q);
    }

    // HELPER: access rule ek hi jagah
    private FileEntity getAccessible(Long id, Long userId, boolean isAdmin) {
        FileEntity file = fileRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("File not found"));
        if(!isAdmin && !file.getOwnerId().equals(userId)) {
            throw new NotFoundException("File not found"); // Intentionally returning 404 not 403
        }
        return file;
    }

    private String cleanName(String original) {
        String name = StringUtils.getFilename(StringUtils.cleanPath(original==null?"":original));
        if(name == null || name.isBlank()) {
            return "unnamed";
        }
        return name.length() > 255 ? name.substring(0,255):name;
    }
}
