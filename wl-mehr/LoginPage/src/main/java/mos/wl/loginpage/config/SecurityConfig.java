package mos.wl.loginpage.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

/**
 * All pages are public (this app IS the login page). Spring Security is used only for
 * CSRF protection and security headers. Credentials are verified by WebLogic.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, OasProperties oas) throws Exception {
        StringBuilder formAction = new StringBuilder("'self'");
        if (oas.isConfigured()) {
            formAction.append(' ').append(oas.origin());
        }
        String csp = "default-src 'self'; img-src 'self' data:; style-src 'self' 'unsafe-inline'; "
                + "script-src 'self'; font-src 'self'; frame-ancestors 'none'; base-uri 'self'; "
                + "form-action " + formAction;

        http
                .authorizeRequests().anyRequest().permitAll().and()
                .formLogin().disable()
                .httpBasic().disable()
                .logout().disable()
                .headers()
                    .frameOptions().deny()
                    .contentSecurityPolicy(csp).and()
                    .referrerPolicy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER).and();
        return http.build();
    }
}
