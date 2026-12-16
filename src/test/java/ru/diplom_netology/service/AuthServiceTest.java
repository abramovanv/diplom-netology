package ru.diplom_netology.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.diplom_netology.dto.LoginRequest;
import ru.diplom_netology.model.User;
import ru.diplom_netology.repository.UserRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private AuthService authService;
    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setLogin("admin");
        testUser.setPassword("admin");
    }

    @Test
    void login_success() {
        LoginRequest request = new LoginRequest();
        request.setLogin("admin");
        request.setPassword("admin");
        when(userRepository.findByLogin("admin")).thenReturn(Optional.of(testUser));
        String token = authService.login(request);
        assertNotNull(token);
        verify(userRepository).findByLogin("admin");
    }

    @Test
    void login_wrongPassword() {
        LoginRequest request = new LoginRequest();
        request.setLogin("admin");
        request.setPassword("wrong");
        when(userRepository.findByLogin("admin")).thenReturn(Optional.of(testUser));
        assertThrows(IllegalArgumentException.class, () -> authService.login(request));
    }

    @Test
    void login_userNotFound() {
        LoginRequest request = new LoginRequest();
        request.setLogin("unknown");
        request.setPassword("pass");
        when(userRepository.findByLogin("unknown")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> authService.login(request));
    }

    @Test
    void logout_removesToken() {
        LoginRequest request = new LoginRequest();
        request.setLogin("admin");
        request.setPassword("admin");
        when(userRepository.findByLogin("admin")).thenReturn(Optional.of(testUser));
        String token = authService.login(request);
        authService.logout(token);

        assertThrows(IllegalArgumentException.class, () -> authService.userByToken(token));
    }

    @Test
    void userIdByToken_invalidToken() {
        assertThrows(IllegalArgumentException.class, () -> authService.userIdByToken("invalid"));
    }

    @Test
    void userByToken_invalidToken() {
        assertThrows(IllegalArgumentException.class, () -> authService.userByToken("invalid"));
    }
}