package by.bsu.bioinfo.user.web;

import by.bsu.bioinfo.user.service.UserService;
import by.bsu.bioinfo.user.web.dto.AuthDtos.ChangePasswordRequest;
import by.bsu.bioinfo.user.web.dto.AuthDtos.UpdateProfileRequest;
import by.bsu.bioinfo.user.web.dto.AuthDtos.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public UserResponse me(@RequestHeader(USER_ID_HEADER) UUID userId) {
        return userService.profile(userId);
    }

    @PutMapping
    public UserResponse update(@RequestHeader(USER_ID_HEADER) UUID userId, @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(userId, request);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@RequestHeader(USER_ID_HEADER) UUID userId, @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(userId, request);
    }
}
