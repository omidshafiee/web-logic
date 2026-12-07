package mos.wl.usermanagement.security;

import mos.wl.usermanagement.sync.dal.OracleIdentityDal;
import mos.wl.usermanagement.sync.model.WlAppUserRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class WeblogicLoginAuthenticationProvider implements AuthenticationProvider {

    private static final Logger log = LoggerFactory.getLogger(WeblogicLoginAuthenticationProvider.class);

    private static final String APP_LOGIN_USERNAME = "admin1";

    private final Optional<OracleIdentityDal> oracleDalOptional;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public WeblogicLoginAuthenticationProvider(Optional<OracleIdentityDal> oracleDalOptional) {
        this.oracleDalOptional = oracleDalOptional;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String username = normalize(authentication.getName());
        String password = authentication.getCredentials() == null ? null : authentication.getCredentials().toString();

        if (username == null || password == null || password.trim().isEmpty()) {
            throw new BadCredentialsException("Invalid username or password.");
        }

        if (!APP_LOGIN_USERNAME.equalsIgnoreCase(username)) {
            throw new BadCredentialsException("Invalid username or password.");
        }

        WlAppUserRecord user = loadUserRecord(APP_LOGIN_USERNAME);
        if (user == null) {
            throw new BadCredentialsException("Invalid username or password.");
        }

        if (user.isLocked() || !user.isActive()) {
            throw new BadCredentialsException("Invalid username or password.");
        }

        String storedHash = normalize(user.getPasswordHash());
        if (storedHash == null || !passwordEncoder.matches(password, storedHash)) {
            throw new BadCredentialsException("Invalid username or password.");
        }

        List<SimpleGrantedAuthority> authorities = new ArrayList<SimpleGrantedAuthority>();
        authorities.add(new SimpleGrantedAuthority("ROLE_APP_ADMIN"));
        return new UsernamePasswordAuthenticationToken(APP_LOGIN_USERNAME, null, authorities);
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }

    private WlAppUserRecord loadUserRecord(String username) {
        if (!oracleDalOptional.isPresent()) {
            throw new BadCredentialsException("Invalid username or password.");
        }
        try {
            return oracleDalOptional.get().findAppLoginUser(username);
        } catch (Exception ex) {
            log.error("Login lookup failed for '{}': unable to query WL_APP_USERS in Oracle", username, ex);
            throw new BadCredentialsException("Invalid username or password.", ex);
        }
    }

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
