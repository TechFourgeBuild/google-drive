package com.googledrive.fileservice.repository;

import com.googledrive.fileservice.entity.FileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


import java.util.List;

@Repository
public interface FileRepository extends JpaRepository<FileEntity, Long> {

    // USER's own files
    List<FileEntity> findByOwnerIdAndFolderId(Long ownerId, Long folderId);
    List<FileEntity> findByOwnerIdAndFolderIdIsNull(Long ownerId);

    // ADMIN can check everyone's files
    List<FileEntity> findByFolderId(Long folderId);
    List<FileEntity> findByFolderIdIsNull();

    // For Search service
    List<FileEntity> findByNameContainingIgnoreCase(String query);
    List<FileEntity> findByOwnerIdAndNameContainingIgnoreCase(Long ownerId, String query);
}
