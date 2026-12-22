package com.googledrive.folderservice.service;

import com.googledrive.folderservice.entity.FolderEntity;
import com.googledrive.folderservice.exception.ConflictException;
import com.googledrive.folderservice.exception.NotFoundException;
import com.googledrive.folderservice.repository.FolderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FolderService {

    private final FolderRepository folderRepository;

    @Transactional
    public FolderEntity create(String name, Long parentId, Long userId) {
        String clean = name.trim();

        if(parentId != null) {
            FolderEntity parent = findOrThrow(parentId);
            if(!parent.getOwnerId().equals(userId)) {
                throw new NotFoundException("Parent folder not found");
            }
        }
        if(nameTaken(userId, parentId, clean)) {
            throw new ConflictException("A folder with this name already exists here");
        }

        return folderRepository.save(FolderEntity.builder()
                .name(clean)
                .parentId(parentId)
                .ownerId(userId)
                .build());
    }

    @Transactional(readOnly = true)
    public List<FolderEntity> list(Long parentId, Long userId, boolean isAdmin) {
        if(isAdmin) {
            return parentId == null
                    ? folderRepository.findByParentIdIsNull()
                    : folderRepository.findByParentId(parentId);
        }
        return parentId == null
                ? folderRepository.findByOwnerIdAndParentIdIsNull(userId)
                : folderRepository.findByOwnerIdAndParentId(userId,parentId);
    }

    @Transactional(readOnly = true)
    public FolderEntity get(Long id, Long userId, boolean isAdmin) {
        return getAccessible(id, userId, isAdmin);
    }

    @Transactional
    public FolderEntity rename(Long id, String newName, Long userId, boolean isAdmin) {
        FolderEntity folder = getAccessible(id, userId, isAdmin);
        String clean = newName.trim();

        boolean sameNameDifferentCase = clean.equalsIgnoreCase(folder.getName());
        if(!sameNameDifferentCase && nameTaken(folder.getOwnerId(), folder.getParentId(), clean)) {
            throw new ConflictException("A folder with this name already exists here");
        }
        folder.setName(clean);
        return folderRepository.save(folder);
    }

    @Transactional
    public void delete(Long id, Long userId, boolean isAdmin) {
        FolderEntity folder = getAccessible(id, userId, isAdmin);
        if(folderRepository.existsByParentId(folder.getId())) {
            throw new ConflictException("Folder is not empty");
        }
        folderRepository.delete(folder);
    }

    @Transactional(readOnly = true)
    public List<FolderEntity> search(String query, Long userId, boolean isAdmin) {
        String q = query.trim();
        return isAdmin
                ? folderRepository.findByNameContainingIgnoreCase(q)
                : folderRepository.findByOwnerIdAndNameContainingIgnoreCase(userId, q);
    }

    private FolderEntity getAccessible(Long id, Long userId, boolean isAdmin) {
        FolderEntity folder = findOrThrow(id);
        if(!isAdmin && !folder.getOwnerId().equals(userId)) {
            throw new NotFoundException("Folder not found");
        }
        return folder;
    }

    private FolderEntity findOrThrow(Long id) {
        return folderRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Folder Not found"));
    }

    private boolean nameTaken(Long ownerId, Long parentId, String name) {
        return parentId == null
                ? folderRepository.existsByOwnerIdAndParentIdIsNullAndNameIgnoreCase(ownerId, name)
                : folderRepository.existsByOwnerIdAndParentIdAndNameIgnoreCase(ownerId, parentId, name);
    }

}
