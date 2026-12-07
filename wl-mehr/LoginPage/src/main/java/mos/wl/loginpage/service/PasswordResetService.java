package mos.wl.loginpage.service;

import mos.wl.loginpage.config.PasswordResetProperties;
import mos.wl.loginpage.dal.UserAuthDal;
import mos.wl.loginpage.model.ResetTokenRecord;
import mos.wl.loginpage.model.UserRecord;
import mos.wl.loginpage.weblogic.WeblogicUserAdmin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;

@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private final UserAuthDal dal;
    private final WeblogicUserAdmin weblogic;
    private final MailService mail;
    private final PasswordPolicy policy;
    private final PasswordResetProperties props;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(UserAuthDal dal, WeblogicUserAdmin weblogic, MailService mail,
                                PasswordPolicy policy, PasswordResetProperties props) {
        this.dal = dal;
        this.weblogic = weblogic;
        this.mail = mail;
        this.policy = policy;
        this.props = props;
    }

    /**
     * Never reveals whether the user exists. All failures are logged only.
     *
     * @param baseUrl public base URL of this app (no trailing slash) used for the e-mail link
     */
    public void requestReset(String rawUsername, String rawEmail, String baseUrl, String clientIp) {
        try {
            String username = rawUsername == null ? "" : rawUsername.trim();
            String email = rawEmail == null ? "" : rawEmail.trim();
            if (username.isEmpty() || email.isEmpty() || props.isExempt(username)) {
                return;
            }
            UserRecord user = dal.findUser(username);
            if (user == null || user.getEmail() == null || !user.getEmail().trim().equalsIgnoreCase(email)
                    || user.isInactive() || user.isLockedPermanently()) {
                return;
            }
            long now = System.currentTimeMillis();
            Timestamp last = dal.latestTokenCreatedAt(username);
            if (last != null && now - last.getTime() < props.getRequestIntervalSeconds() * 1000L) {
                return;
            }
            if (!weblogic.userExists(username)) {
                return;
            }

            String token = newToken();
            dal.insertToken(username, sha256(token),
                    new Timestamp(now + props.getTokenMinutes() * 60L * 1000L), clientIp);

            String link = baseUrl + "/reset-password?token=" + token;
            mail.send(user.getEmail().trim(), "بازیابی رمز عبور",
                    "سلام،\n\nبرای تعیین رمز عبور جدید روی لینک زیر کلیک کنید. "
                            + "این لینک " + props.getTokenMinutes() + " دقیقه معتبر است و فقط یک بار قابل استفاده است.\n\n"
                            + link + "\n\nاگر شما این درخواست را نداده‌اید، این ایمیل را نادیده بگیرید.");
        } catch (SQLException | RuntimeException e) {
            log.error("Password reset request failed: {}", e.toString());
        }
    }

    public boolean isTokenValid(String token) {
        try {
            return validRecord(token) != null;
        } catch (SQLException | RuntimeException e) {
            log.error("Token check failed: {}", e.toString());
            return false;
        }
    }

    public ResetResult resetPassword(String token, String newPassword, String confirm) {
        String hash;
        ResetTokenRecord rec;
        try {
            rec = validRecord(token);
            if (rec == null) {
                return ResetResult.of(ResetResult.Status.INVALID_TOKEN);
            }
            if (newPassword == null || !newPassword.equals(confirm)) {
                return ResetResult.of(ResetResult.Status.MISMATCH);
            }
            List<String> errors = policy.validate(newPassword, rec.getUsername());
            if (!errors.isEmpty()) {
                return new ResetResult(ResetResult.Status.POLICY, errors);
            }
            hash = sha256(token);
            // consume first: guarantees single use even under concurrent requests
            if (!dal.consumeToken(hash, new Timestamp(System.currentTimeMillis()))) {
                return ResetResult.of(ResetResult.Status.INVALID_TOKEN);
            }
        } catch (SQLException | RuntimeException e) {
            log.error("Password reset validation failed: {}", e.toString());
            return ResetResult.of(ResetResult.Status.FAILED);
        }

        String username = rec.getUsername();
        String previousHash = null;
        boolean oracleUpdated = false;
        try {
            UserRecord user = dal.findUser(username);
            if (user == null || props.isExempt(username)) {
                dal.reactivateToken(hash);
                return ResetResult.of(ResetResult.Status.INVALID_TOKEN);
            }
            previousHash = user.getAppPasswordHash();

            // Oracle first, then WebLogic; Oracle is rolled back if WebLogic fails
            dal.updatePasswordHash(username, encoder.encode(newPassword));
            oracleUpdated = true;
            weblogic.resetPassword(username, newPassword);

            dal.invalidateTokens(username, new Timestamp(System.currentTimeMillis()));
            log.info("Password reset completed for user '{}'", username);
            return ResetResult.of(ResetResult.Status.SUCCESS);
        } catch (SQLException | RuntimeException e) {
            log.error("Password reset failed for user '{}': {}", username, e.toString());
            if (oracleUpdated) {
                try {
                    dal.updatePasswordHash(username, previousHash);
                } catch (SQLException | RuntimeException re) {
                    log.error("ROLLBACK of Oracle hash failed for user '{}': {}", username, re.toString());
                }
            }
            try {
                dal.reactivateToken(hash);
            } catch (SQLException | RuntimeException re) {
                log.error("Could not reactivate reset token: {}", re.toString());
            }
            return ResetResult.of(ResetResult.Status.FAILED);
        }
    }

    private ResetTokenRecord validRecord(String token) throws SQLException {
        if (token == null || !token.matches("[0-9a-f]{64}")) {
            return null;
        }
        ResetTokenRecord rec = dal.findToken(sha256(token));
        if (rec == null || rec.getUsedAt() != null || rec.getExpiresAt() == null
                || rec.getExpiresAt().getTime() <= System.currentTimeMillis()) {
            return null;
        }
        return rec;
    }

    private String newToken() {
        byte[] b = new byte[32];
        random.nextBytes(b);
        return toHex(b);
    }

    static String sha256(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return toHex(md.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String toHex(byte[] bytes) {
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xFF;
            out[i * 2] = HEX[v >>> 4];
            out[i * 2 + 1] = HEX[v & 0x0F];
        }
        return new String(out);
    }
}
