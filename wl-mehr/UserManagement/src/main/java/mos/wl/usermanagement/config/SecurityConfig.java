package mos.wl.usermanagement.config;

import mos.wl.usermanagement.security.WeblogicLoginAuthenticationProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.config.annotation.web.configurers.ExpressionUrlAuthorizationConfigurer;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.session.SessionAuthenticationException;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.util.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Configuration
public class SecurityConfig extends WebSecurityConfigurerAdapter {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    private final ApiSecurityProperties apiSecurityProperties;
    private final WeblogicLoginAuthenticationProvider weblogicLoginAuthenticationProvider;

    public SecurityConfig(ApiSecurityProperties apiSecurityProperties,
                          WeblogicLoginAuthenticationProvider weblogicLoginAuthenticationProvider) {
        this.apiSecurityProperties = apiSecurityProperties;
        this.weblogicLoginAuthenticationProvider = weblogicLoginAuthenticationProvider;
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        ExpressionUrlAuthorizationConfigurer<HttpSecurity>.ExpressionInterceptUrlRegistry authz = http
                .csrf().disable()
                .authorizeRequests();

        authz.antMatchers("/css/**", "/js/**", "/images/**", "/webfonts/**", "/yekan/**").permitAll()
                .antMatchers("/health", "/health/live", "/health/ready").permitAll()
                .antMatchers("/login").permitAll()
                .antMatchers("/", "/ui", "/ui/**").hasRole("APP_ADMIN");

        if (apiSecurityProperties.isEnabled()) {
            authz.antMatchers("/api/um/**").hasRole("UM_ADMIN");
        } else {
            log.warn("API security is disabled (um.api.security.enabled=false). /api/um/** endpoints are open.");
            authz.antMatchers("/api/um/**").permitAll();
        }

        authz.anyRequest().authenticated()
                .and()
                .formLogin()
                .loginPage("/login")
                .defaultSuccessUrl("/ui", true)
                .failureHandler((request, response, exception) -> {
                    String loginUrl = request.getContextPath() + "/login";
                    if (exception instanceof SessionAuthenticationException) {
                        response.sendRedirect(loginUrl + "?sessionActive=true");
                        return;
                    }
                    response.sendRedirect(loginUrl + "?error=true");
                })
                .permitAll()
                .and()
                .logout()
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
                .and()
                .sessionManagement()
                .maximumSessions(1)
                .maxSessionsPreventsLogin(true)
                .sessionRegistry(sessionRegistry());

        if (apiSecurityProperties.isEnabled()) {
            http.httpBasic();
        }
    }

    @Override
    protected void configure(AuthenticationManagerBuilder auth) throws Exception {
        auth.authenticationProvider(weblogicLoginAuthenticationProvider);

        if (!apiSecurityProperties.isEnabled()) {
            return;
        }

        String username = normalize(apiSecurityProperties.getUsername());
        String password = normalize(apiSecurityProperties.getPassword());
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new IllegalStateException(
                    "API security credentials are missing. Configure um.api.security.username and "
                            + "um.api.security.password (or env vars UM_API_SECURITY_USERNAME and "
                            + "UM_API_SECURITY_PASSWORD).");
        }

        auth.inMemoryAuthentication()
                .withUser(username)
                .password(passwordEncoder().encode(password))
                .roles("UM_ADMIN");
    }

    private static String normalize(String value) {
        return value == null ? null : value.trim();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public static HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }
}
