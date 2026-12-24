package mk.znajko.config;

import mk.znajko.security.JwtAuthFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthFilter jwtAuthFilter) throws Exception {
        http
                // REST API со JWT: без сесии и без CSRF токени
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // H2 конзолата се прикажува во iframe
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))
                .authorizeHttpRequests(auth -> auth
                        // фронтенд и WebSocket
                        .requestMatchers("/", "/*.html", "/css/**", "/js/**", "/img/**", "/favicon.ico", "/error").permitAll()
                        .requestMatchers("/ws/**", "/h2-console/**").permitAll()
                        // најава и регистрација
                        .requestMatchers("/api/auth/register", "/api/auth/login").permitAll()
                        // темите ги гледаат сите (прогресот само најавените)
                        .requestMatchers(HttpMethod.GET, "/api/topics").permitAll()
                        // прикачените аватари се гледаат и во лобито, каде играчите немаат сметка
                        .requestMatchers(HttpMethod.GET, "/api/avatars/*").permitAll()
                        // играчите во игра во живо немаат сметка, се препознаваат по таен токен
                        .requestMatchers(HttpMethod.GET, "/api/games/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/games/*/join", "/api/games/*/answer",
                                "/api/games/*/review").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/chat/live/**").permitAll()
                        .anyRequest().authenticated())
                // 401 наместо пренасочување кон login страна
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
