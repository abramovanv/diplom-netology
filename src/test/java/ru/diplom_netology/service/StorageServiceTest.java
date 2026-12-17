package ru.diplom_netology.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;
import ru.diplom_netology.model.FileMetadata;
import ru.diplom_netology.model.User;
import ru.diplom_netology.repository.FileRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StorageServiceTest {
    @Mock
    private FileRepository fileRepository;

    @TempDir
    Path tempDir;

    @InjectMocks
    private StorageService storageService;
    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setLogin("testuser");
        testUser.setPassword("pass");

        ReflectionTestUtils.setField(storageService, "storagePath", tempDir.toString());
    }

    @Test
    void upload_success() throws IOException {
        MultipartFile file = new MockMultipartFile("file", "test.txt", "text/plain", "test content".getBytes());
        when(fileRepository.existsByFilenameAndOwner("test.txt", testUser)).thenReturn(false);
        when(fileRepository.save(any(FileMetadata.class))).thenAnswer(invocation -> invocation.getArgument(0));
        FileMetadata result = storageService.upload(testUser, "test.txt", file);
        assertNotNull(result);
        assertEquals("test.txt", result.getFilename());
        verify(fileRepository).save(any(FileMetadata.class));
    }

    @Test
    void upload_duplicate() throws IOException {
        MultipartFile file = new MockMultipartFile("file", "test.txt", "text/plain", "test content".getBytes());
        when(fileRepository.existsByFilenameAndOwner("test.txt", testUser)).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> storageService.upload(testUser, "test.txt", file));
    }

    @Test
    void list_withLimit() {
        FileMetadata file1 = FileMetadata.builder().filename("file1.txt").size(100).build();
        FileMetadata file2 = FileMetadata.builder().filename("file2.txt").size(200).build();
        FileMetadata file3 = FileMetadata.builder().filename("file3.txt").size(300).build();
        when(fileRepository.findByOwner(testUser)).thenReturn(Arrays.asList(file1, file2, file3));
        List<FileMetadata> result = storageService.list(testUser, 2);
        assertEquals(2, result.size());
        verify(fileRepository).findByOwner(testUser);
    }

    @Test
    void list_withoutLimit() {
        FileMetadata file1 = FileMetadata.builder().filename("file1.txt").size(100).build();
        FileMetadata file2 = FileMetadata.builder().filename("file2.txt").size(200).build();
        when(fileRepository.findByOwner(testUser)).thenReturn(Arrays.asList(file1, file2));
        List<FileMetadata> result = storageService.list(testUser, null);
        assertEquals(2, result.size());
    }

    @Test
    void delete_success() throws IOException {
        FileMetadata file = FileMetadata.builder().filename("test.txt").size(100).build();
        when(fileRepository.findByFilenameAndOwner("test.txt", testUser)).thenReturn(Optional.of(file));
        storageService.delete(testUser, "test.txt");
        verify(fileRepository).delete(file);
    }

    @Test
    void download_fileNotFound() {
        assertThrows(IllegalArgumentException.class, () -> storageService.download(testUser, "missing.txt"));
    }
}