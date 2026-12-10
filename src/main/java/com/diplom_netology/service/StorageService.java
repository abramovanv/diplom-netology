package com.diplom_netology.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.diplom_netology.dto.FileListItem;
import com.diplom_netology.model.FileMetadata;
import com.diplom_netology.model.User;
import com.diplom_netology.repository.FileRepository;

import java.io.IOException;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StorageService {

    private final FileRepository fileRepository;
    private final AuthService authService;

    @Value("${storage.path:./data}")
    private String storagePath;

    private Path userDir(Long userId) {
        Path p = Paths.get(storagePath, "user_" + userId);
        try {
            Files.createDirectories(p);
        } catch (IOException e) {
            throw new RuntimeException("Cannot create storage dir", e);
        }
        return p;
    }

    private User user(String token) {
        return authService.userByToken(token);
    }

    public FileMetadata upload(String token, String filename, MultipartFile file) throws IOException {
        User owner = user(token);
        if (fileRepository.existsByFilenameAndOwner(filename, owner)) {
            throw new IllegalArgumentException("File already exists");
        }
        Path dest = userDir(owner.getId()).resolve(filename);
        file.transferTo(dest);

        FileMetadata meta = FileMetadata.builder()
                .filename(filename)
                .size(file.getSize())
                .hash(md5(dest))
                .uploadedAt(Instant.now())
                .owner(owner)
                .build();
        return fileRepository.save(meta);
    }

    public byte[] download(String token, String filename) throws IOException {
        User owner = user(token);
        Path p = userDir(owner.getId()).resolve(filename);
        if (!Files.exists(p)) throw new IllegalArgumentException("File not found");
        return Files.readAllBytes(p);
    }

    public void delete(String token, String filename) throws IOException {
        User owner = user(token);
        Path p = userDir(owner.getId()).resolve(filename);
        Files.deleteIfExists(p);
        fileRepository.findByFilenameAndOwner(filename, owner)
                .ifPresent(fileRepository::delete);
    }

    public void rename(String token, String filename, String newName) throws IOException {
        User owner = user(token);
        Path p = userDir(owner.getId()).resolve(filename);
        Path target = userDir(owner.getId()).resolve(newName);
        if (!Files.exists(p)) throw new IllegalArgumentException("File not found");
        Files.move(p, target, StandardCopyOption.REPLACE_EXISTING);
        fileRepository.findByFilenameAndOwner(filename, owner).ifPresent(meta -> {
            meta.setFilename(newName);
            fileRepository.save(meta);
        });
    }

    public List<FileListItem> list(String token, Integer limit) {
        User owner = user(token);
        List<FileMetadata> files = fileRepository.findByOwner(owner);
        return files.stream()
                .limit(limit != null ? limit : files.size())
                .map(f -> FileListItem.builder()
                        .filename(f.getFilename())
                        .size(f.getSize())
                        .build())
                .collect(Collectors.toList());
    }

    private String md5(Path p) {
        try {
            byte[] d = MessageDigest.getInstance("MD5").digest(Files.readAllBytes(p));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
