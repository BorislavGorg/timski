package mk.znajko.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private static final String LANGUAGES = "mk|en";
    private static final String THEMES = "light|dark|system";

    private AuthDtos() {
    }

    /**
     * @param avatar      готов аватар ("fox"); може да е null (тогаш се користи основниот)
     * @param avatarImage своја слика како data URL, веќе исечена во браузерот; има предност пред avatar
     */
    public record RegisterRequest(
            @NotBlank(message = "{validation.username.required}")
            @Size(min = 3, max = 20, message = "{validation.username.size}")
            @Pattern(regexp = "^[\\p{L}0-9_.]+$", message = "{validation.username.pattern}")
            String username,
            @NotBlank(message = "{validation.password.required}")
            @Size(min = 6, max = 100, message = "{validation.password.size}")
            String password,
            String avatar,
            String avatarImage,
            @Pattern(regexp = LANGUAGES, message = "{validation.language}") String language,
            @Pattern(regexp = THEMES, message = "{validation.theme}") String theme) {
    }

    public record LoginRequest(
            @NotBlank(message = "{validation.username.required}") String username,
            @NotBlank(message = "{validation.password.required}") String password) {
    }

    /** Профилот на најавениот корисник. language и theme се null ако уште не избрал. */
    public record UserDto(Long id, String username, String role, String avatar, String language, String theme) {
    }

    public record AuthResponse(String token, UserDto user) {
    }

    /** Се менува само она што не е null. */
    public record PreferencesRequest(
            @Pattern(regexp = LANGUAGES, message = "{validation.language}") String language,
            @Pattern(regexp = THEMES, message = "{validation.theme}") String theme) {
    }

    public record AvatarRequest(String avatar, String avatarImage) {
    }
}
