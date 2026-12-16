package ru.diplom_netology.controller;

import ru.diplom_netology.dto.*;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.diplom_netology.dto.*;
import ru.diplom_netology.service.AuthService;
import ru.diplom_netology.service.StorageService;

import java.io.IOException;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class CloudController {

    private final AuthService authService;
    private final StorageService storageService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest req) {
        try {
            String token = authService.login(req);
            return ResponseEntity.ok(new LoginResponse(token));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(error(e.getMessage()));
        }
    }


    @PostMapping("/file")
    public ResponseEntity<?> upload(@RequestHeader("auth-token") String token,
                                    @RequestParam("filename") String filename,
                                    @RequestParam("file") MultipartFile file) {
        try {
            storageService.upload(token, filename, file);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(error(e.getMessage()));
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(error("Upload failed"));
        }
    }

    @DeleteMapping("/file")
    public ResponseEntity<?> delete(@RequestHeader("auth-token") String token,
                                    @RequestParam("filename") String filename) {
        try {
            storageService.delete(token, filename);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error(e.getMessage()));
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(error("Delete failed"));
        }
    }

    @GetMapping("/file")
    public ResponseEntity<?> download(@RequestHeader("auth-token") String token,
                                      @RequestParam("filename") String filename,
                                      HttpServletResponse response) {
        try {
            byte[] data = storageService.download(token, filename);
            response.setContentType("application/octet-stream");
            response.setHeader("Content-Disposition", "attachment; filename=" + filename + "");
            StreamUtils.copy(data, response.getOutputStream());
            return null;
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error(e.getMessage()));
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(error("Download failed"));
        }
    }

    @PutMapping("/file")
    public ResponseEntity<?> rename(@RequestHeader("auth-token") String token,
                                    @RequestParam("filename") String filename,
                                    @RequestBody RenameRequest req) {
        try {
            storageService.rename(token, filename, req.getName());
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(error(e.getMessage()));
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(error("Rename failed"));
        }
    }

    @GetMapping("/list")
    public ResponseEntity<?> list(@RequestHeader("auth-token") String token,
                                  @RequestParam(value = "limit", required = false) Integer limit) {
        try {
            List<FileListItem> items = storageService.list(token, limit);
            return ResponseEntity.ok(items);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(error("List failed"));
        }
    }

    private ErrorResponse error(String message) {
        return ErrorResponse.builder().message(message).id(400).build();
    }
}
