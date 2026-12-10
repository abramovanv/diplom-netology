package com.diplom_netology.repository;

import com.diplom_netology.model.FileMetadata;
import com.diplom_netology.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FileRepository extends JpaRepository<FileMetadata, Long> {
    Optional<FileMetadata> findByFilenameAndOwner(String filename, User owner);
    List<FileMetadata> findByOwner(User owner);
    boolean existsByFilenameAndOwner(String filename, User owner);
}
