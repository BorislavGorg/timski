package mk.znajko.security;

import mk.znajko.model.Role;

/** Најавениот корисник, како што го гледаат контролерите (@AuthenticationPrincipal). */
public record AuthUser(Long id, String username, Role role) {
}
