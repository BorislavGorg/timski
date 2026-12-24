package mk.znajko;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// UserDetailsServiceAutoConfiguration е исклучен бидејќи најавата ја правиме сами со JWT
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class ZnajkoApplication {

    public static void main(String[] args) {
        SpringApplication.run(ZnajkoApplication.class, args);
    }
}
