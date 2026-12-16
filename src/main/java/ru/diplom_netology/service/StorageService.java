package ru.diplom_netology.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import ru.diplom_netology.dto.FileListItem;
import ru.diplom_netology.model.FileMetadata;
import ru.diplom_netology.model.User;
import ru.diplom_netology.repository.FileRepository;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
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
        log.info("Загрузка файла: filename={}, size={}, userId={}", filename, file.getSize(), owner.getId());
        if (fileRepository.existsByFilenameAndOwner(filename, owner)) {
            log.warn("Файл уже существует: filename={}, userId={}", filename, owner.getId());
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
        FileMetadata saved = fileRepository.save(meta);
        log.info("Файл загружен: filename={}, id={}", filename, saved.getId());
        return saved;
    }


    public byte[] download(String token, String filename) throws IOException {
        User owner = user(token);
        Path p = userDir(owner.getId()).resolve(filename);
        if (!Files.exists(p)) {
            log.warn("Файл не найден при скачивании: filename={}, userId={}", filename, owner.getId());
            throw new IllegalArgumentException("File not found");
        }
        log.info("Скачивание файла: filename={}, userId={}", filename, owner.getId());
        return Files.readAllBytes(p);
    }

    public void delete(String token, String filename) throws IOException {
        User owner = user(token);
        log.info("Удаление файла: filename={}, userId={}", filename, owner.getId());
        Path p = userDir(owner.getId()).resolve(filename);
        Files.deleteIfExists(p);
        fileRepository.findByFilenameAndOwner(filename, owner)
                .ifPresent(fileRepository::delete);
    }

    public List<FileListItem> list(String token, Integer limit) {
        User owner = user(token);
        log.info("Запрос списка файлов: userId={}, limit={}", owner.getId(), limit);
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
