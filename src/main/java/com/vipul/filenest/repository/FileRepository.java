package com.vipul.filenest.repository;

import com.vipul.filenest.entity.FileEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FileRepository extends JpaRepository<FileEntity, Long> {
    List<FileEntity> findByOwnerIdAndFolderId(Long ownerId, Long folderId);
    Optional<FileEntity> findByIdAndOwnerId(Long id, Long ownerId);
    Optional<FileEntity> findFirstByChecksumOrderByIdAsc(String checksum);
    long countByStoredNameAndIdNot(String storedName, Long id);
}
