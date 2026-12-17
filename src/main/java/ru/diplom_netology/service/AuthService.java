package ru.diplom_netology.service;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.diplom_netology.dto.LoginRequest;
import ru.diplom_netology.model.User;
import ru.diplom_netology.repository.UserRepository;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final Map<String, Long> activeTokens = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        if (userRepository.findByLogin("admin").isEmpty()) {
            User u = new User();
            u.setLogin("admin");
            u.setPassword("admin");
            userRepository.save(u);
        }
    }

    public String login(LoginRequest req) {
        User user = userRepository.findByLogin(req.getLogin())
                .orElseThrow(() -> {
                    log.warn("Неудачный вход: пользователь не найден, login={}", req.getLogin());
                    return new IllegalArgumentException("Bad credentials");

                });
        if (!user.getPassword().equals(req.getPassword())) {
            log.warn("Неудачный вход: неверный пароль, login={}", req.getLogin());
            throw new IllegalArgumentException("Bad credentials");
        }
        String token = UUID.randomUUID().toString();
        activeTokens.put(token, user.getId());
        log.info("Вход выполнен: login={}, userId={}", req.getLogin(), user.getId());
        return token;
    }

    public void logout(String token) {
        activeTokens.remove(token);
        log.info("Выход выполнен");
    }

    public Long userIdByToken(String token) {
        Long id = activeTokens.get(token);
        if (id == null) throw new IllegalArgumentException("Unauthorized");
        return id;
    }

    public User userByToken(String token) {
        return userRepository.findById(userIdByToken(token))
                .orElseThrow(() -> new IllegalArgumentException("Unauthorized"));
    }
}
