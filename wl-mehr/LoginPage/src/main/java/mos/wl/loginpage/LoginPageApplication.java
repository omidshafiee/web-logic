package mos.wl.loginpage;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

// No Spring Security user store: authentication is done against WebLogic, never by Spring Security itself
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class LoginPageApplication extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(LoginPageApplication.class);
    }

    public static void main(String[] args) {
        SpringApplication.run(LoginPageApplication.class, args);
    }
}
