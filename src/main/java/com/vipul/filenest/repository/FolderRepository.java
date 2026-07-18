package com.vipul.filenest.repository;

import com.vipul.filenest.entity.Folder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FolderRepository extends JpaRepository<Folder, Long> {
    List<Folder> findByOwnerIdAndParentFolderId(Long ownerId, Long parentFolderId);
    Optional<Folder> findByIdAndOwnerId(Long id, Long ownerId);
    boolean existsByOwnerIdAndParentFolderIdAndName(Long ownerId, Long parentFolderId, String name);
}
