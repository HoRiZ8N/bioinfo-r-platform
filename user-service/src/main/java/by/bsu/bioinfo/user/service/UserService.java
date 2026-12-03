package by.bsu.bioinfo.user.service;

import by.bsu.bioinfo.user.domain.User;
import by.bsu.bioinfo.user.repository.UserRepository;
import by.bsu.bioinfo.user.security.JwtIssuer;
import by.bsu.bioinfo.user.web.ApiException;
import by.bsu.bioinfo.user.web.dto.AuthDtos.ChangePasswordRequest;
import by.bsu.bioinfo.user.web.dto.AuthDtos.LoginRequest;
import by.bsu.bioinfo.user.web.dto.AuthDtos.RegisterRequest;
import by.bsu.bioinfo.user.web.dto.AuthDtos.TokenResponse;
import by.bsu.bioinfo.user.web.dto.AuthDtos.UpdateProfileRequest;
import by.bsu.bioinfo.user.web.dto.AuthDtos.UserResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtIssuer jwtIssuer;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder, JwtIssuer jwtIssuer) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtIssuer = jwtIssuer;
    }

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Пользователь с таким email уже зарегистрирован");
        }
        User user = users.save(new User(email, passwordEncoder.encode(request.password()), request.fullName().trim(), blankToNull(request.organization())));
        return token(user);
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        User user = users.findByEmailIgnoreCase(request.email().trim())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Неверный email или пароль"));
        return token(user);
    }

    @Transactional(readOnly = true)
    public UserResponse profile(UUID userId) {
        return toResponse(find(userId));
    }

    @Transactional
    public UserResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = find(userId);
        user.setFullName(request.fullName().trim());
        user.setOrganization(blankToNull(request.organization()));
        return toResponse(user);
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = find(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Текущий пароль указан неверно");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    }

    private User find(UUID userId) {
        return users.findById(userId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Пользователь не найден"));
    }

    private TokenResponse token(User user) {
        return new TokenResponse(jwtIssuer.issue(user), jwtIssuer.ttlSeconds(), toResponse(user));
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getOrganization(), user.getCreatedAt());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
