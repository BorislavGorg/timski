package mk.znajko.service;

import mk.znajko.avatar.AvatarService;
import mk.znajko.model.AppUser;
import mk.znajko.model.Role;
import mk.znajko.repository.AppUserRepository;
import mk.znajko.security.AuthUser;
import mk.znajko.security.JwtService;
import mk.znajko.web.ApiException;
import mk.znajko.web.dto.AuthDtos.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Регистрација, најава и профил (аватар, јазик, тема). */
@Service
public class AuthService {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AvatarService avatarService;

    public AuthService(AppUserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
                       AvatarService avatarService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.avatarService = avatarService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String username = request.username().trim();
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw ApiException.conflict("error.username.taken");
        }
        AppUser user = new AppUser(username, passwordEncoder.encode(request.password()), Role.USER);
        user.setAvatar(avatarService.save(avatarService.prepare(request.avatar(), request.avatarImage(), null)));
        user.setLanguage(request.language());
        user.setTheme(request.theme());
        return toResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        AppUser user = userRepository.findByUsernameIgnoreCase(request.username().trim())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "error.login.failed"));
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public UserDto profile(AuthUser user) {
        return toDto(load(user));
    }

    @Transactional
    public UserDto updatePreferences(AuthUser user, PreferencesRequest request) {
        AppUser entity = load(user);
        if (request.language() != null) {
            entity.setLanguage(request.language());
        }
        if (request.theme() != null) {
            entity.setTheme(request.theme());
        }
        return toDto(entity);
    }

    @Transactional
    public UserDto updateAvatar(AuthUser user, AvatarRequest request) {
        AppUser entity = load(user);
        String previous = entity.getAvatar();
        String next = avatarService.save(avatarService.prepare(request.avatar(), request.avatarImage(), previous));
        entity.setAvatar(next);
        if (!next.equals(previous)) {
            avatarService.deleteIfUnused(previous);
        }
        return toDto(entity);
    }

    private AppUser load(AuthUser user) {
        return userRepository.findById(user.id())
                .orElseThrow(() -> ApiException.notFound("error.user.notFound"));
    }

    private AuthResponse toResponse(AppUser user) {
        return new AuthResponse(jwtService.generateToken(user.getUsername()), toDto(user));
    }

    private static UserDto toDto(AppUser user) {
        return new UserDto(user.getId(), user.getUsername(), user.getRole().name(),
                AvatarService.orDefault(user.getAvatar()), user.getLanguage(), user.getTheme());
    }
}
