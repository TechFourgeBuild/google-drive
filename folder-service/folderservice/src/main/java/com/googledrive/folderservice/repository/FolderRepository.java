package com.googledrive.folderservice.repository;

import com.googledrive.folderservice.entity.FolderEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FolderRepository extends JpaRepository<FolderEntity, Long> {

    // list: USER
    List<FolderEntity> findByOwnerIdAndParentId(Long ownerId, Long parentId);
    List<FolderEntity> findByOwnerIdAndParentIdIsNull(Long ownerId);

    // list: ADMIN
    List<FolderEntity> findByParentId(Long parentId);
    List<FolderEntity> findByParentIdIsNull();

    // same naam ka rule
    boolean existsByOwnerIdAndParentIdAndNameIgnoreCase(Long ownerId, Long parentId, String name);
    boolean existsByOwnerIdAndParentIdIsNullAndNameIgnoreCase(Long ownerId, String name);

    // delete se pehle: andar sub-folder hai?
    boolean existsByParentId(Long parentId);

    List<FolderEntity> findByNameContainingIgnoreCase(String name);
    List<FolderEntity> findByOwnerIdAndNameContainingIgnoreCase(Long ownerId, String name);

}
