package mk.znajko.web;

import jakarta.validation.Valid;
import mk.znajko.security.AuthUser;
import mk.znajko.service.AuthService;
import mk.znajko.web.dto.AuthDtos.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public UserDto me(@AuthenticationPrincipal AuthUser user) {
        return authService.profile(user);
    }

    /** Јазик и тема, за изборот да важи и по нова најава или на друг уред. */
    @PatchMapping("/me/preferences")
    public UserDto preferences(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody PreferencesRequest request) {
        return authService.updatePreferences(user, request);
    }

    @PutMapping("/me/avatar")
    public UserDto avatar(@AuthenticationPrincipal AuthUser user, @RequestBody AvatarRequest request) {
        return authService.updateAvatar(user, request);
    }
}
