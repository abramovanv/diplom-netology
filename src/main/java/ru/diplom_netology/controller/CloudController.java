package ru.diplom_netology.controller;

import ru.diplom_netology.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.diplom_netology.model.User;
import ru.diplom_netology.service.AuthService;
import ru.diplom_netology.service.StorageService;
import java.io.IOException;
import java.util.List;
import ru.diplom_netology.model.FileMetadata;
import java.util.stream.Collectors;


@RestController
@RequiredArgsConstructor
public class CloudController {

    private final AuthService authService;
    private final StorageService storageService;

    private byte[] errorBytes(String message) {
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper()
                    .writeValueAsBytes(error(message));
        } catch (Exception e) {
            return message.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }
    }


    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest req) {
        try {
            String token = authService.login(req);
            return ResponseEntity.ok(new LoginResponse(token));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(error(e.getMessage()));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestHeader("auth-token") String token) {
        try {
            authService.logout(token);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(error(e.getMessage()));
        }
    }


    @PostMapping("/file")
    public ResponseEntity<?> upload(@RequestHeader("auth-token") String token,
                                    @RequestParam("filename") String filename,
                                    @RequestParam("file") MultipartFile file) {
        User owner;
        try {
            owner = authService.userByToken(token);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(errorBytes(e.getMessage()));
        }
        try {
            storageService.upload(owner, filename, file);
            return ResponseEntity.ok().build();
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(error("Upload failed"));
        }
    }

    @DeleteMapping("/file")
    public ResponseEntity<?> delete(@RequestHeader("auth-token") String token,
                                    @RequestParam("filename") String filename) {
        User owner;
        try {
            owner = authService.userByToken(token);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(errorBytes(e.getMessage()));
        }
        try {
            storageService.delete(owner, filename);
            return ResponseEntity.ok().build();
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(error("Delete failed"));
        }
    }

    @GetMapping("/file")
    public ResponseEntity<byte[]> download(@RequestHeader("auth-token") String token,
                                           @RequestParam("filename") String filename) {
        User owner;
        try {
            owner = authService.userByToken(token);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(errorBytes(e.getMessage()));
        }
        try {
            byte[] data = storageService.download(owner, filename);
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .body(data);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(errorBytes(e.getMessage()));
        }
    }



    @GetMapping("/list")
    public ResponseEntity<?> list(@RequestHeader("auth-token") String token,
                                  @RequestParam(value = "limit", required = false) Integer limit) {
        User owner;
        try {
            owner = authService.userByToken(token);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(errorBytes(e.getMessage()));
        }
        try {
            List<FileMetadata> files = storageService.list(owner, limit);
            List<FileListItem> items = files.stream()
                    .map(f -> FileListItem.builder()
                            .filename(f.getFilename())
                            .size(f.getSize())
                            .build())
                    .collect(Collectors.toList());
            return ResponseEntity.ok(items);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(error("List failed"));
        }
    }

    private ErrorResponse error(String message) {
        return ErrorResponse.builder().message(message).id(400).build();
    }
}
