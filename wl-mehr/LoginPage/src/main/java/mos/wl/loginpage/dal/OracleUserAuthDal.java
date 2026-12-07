package mos.wl.loginpage.dal;

import mos.wl.loginpage.config.DbProperties;
import mos.wl.loginpage.model.ResetTokenRecord;
import mos.wl.loginpage.model.UserRecord;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;

/** Plain JDBC (same approach as UserManagement). The Oracle driver must be on the server classpath. */
@Repository
public class OracleUserAuthDal implements UserAuthDal {

    private final DbProperties props;

    public OracleUserAuthDal(DbProperties props) {
        this.props = props;
    }

    private Connection open() throws SQLException {
        if (props.getUrl() == null || props.getUrl().trim().isEmpty()) {
            throw new IllegalStateException("sync.db.url (env SYNC_DB_URL) is not configured");
        }
        return DriverManager.getConnection(props.getUrl(), props.getUsername(), props.getPassword());
    }

    @Override
    public UserRecord findUser(String username) throws SQLException {
        String sql = "SELECT USERNAME, EMAIL, STATUS, IS_LOCKED, LOCKED_UNTIL, APP_PASSWORD_HASH "
                + "FROM WL_USERS WHERE USERNAME = ?";
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                UserRecord u = new UserRecord();
                u.setUsername(rs.getString("USERNAME"));
                u.setEmail(rs.getString("EMAIL"));
                u.setStatus(rs.getString("STATUS"));
                u.setLocked(rs.getInt("IS_LOCKED") == 1);
                u.setLockedUntil(rs.getTimestamp("LOCKED_UNTIL"));
                u.setAppPasswordHash(rs.getString("APP_PASSWORD_HASH"));
                return u;
            }
        }
    }

    @Override
    public void updatePasswordHash(String username, String bcryptHash) throws SQLException {
        String sql = "UPDATE WL_USERS SET APP_PASSWORD_HASH = ?, UPDATED_AT = SYSTIMESTAMP WHERE USERNAME = ?";
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (bcryptHash == null) {
                ps.setNull(1, Types.VARCHAR);
            } else {
                ps.setString(1, bcryptHash);
            }
            ps.setString(2, username);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("WL_USERS row not found for password update");
            }
        }
    }

    @Override
    public void lockUser(String username, Timestamp until) throws SQLException {
        String sql = "UPDATE WL_USERS SET IS_LOCKED = 1, STATUS = 'LOCKED', LOCKED_UNTIL = ?, "
                + "UPDATED_AT = SYSTIMESTAMP WHERE USERNAME = ?";
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, until);
            ps.setString(2, username);
            ps.executeUpdate();
        }
    }

    @Override
    public void unlockUser(String username) throws SQLException {
        String sql = "UPDATE WL_USERS SET IS_LOCKED = 0, STATUS = 'ACTIVE', LOCKED_UNTIL = NULL, "
                + "UPDATED_AT = SYSTIMESTAMP WHERE USERNAME = ? AND LOCKED_UNTIL IS NOT NULL";
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.executeUpdate();
        }
    }

    @Override
    public void insertToken(String username, String tokenHash, Timestamp expiresAt, String requestIp)
            throws SQLException {
        try (Connection c = open()) {
            // housekeeping: drop tokens expired for more than one day
            try (PreparedStatement purge = c.prepareStatement(
                    "DELETE FROM WL_PASSWORD_RESET_TOKENS WHERE EXPIRES_AT < SYSTIMESTAMP - INTERVAL '1' DAY")) {
                purge.executeUpdate();
            }
            String sql = "INSERT INTO WL_PASSWORD_RESET_TOKENS (USERNAME, TOKEN_HASH, EXPIRES_AT, REQUEST_IP) "
                    + "VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, username);
                ps.setString(2, tokenHash);
                ps.setTimestamp(3, expiresAt);
                ps.setString(4, requestIp);
                ps.executeUpdate();
            }
        }
    }

    @Override
    public ResetTokenRecord findToken(String tokenHash) throws SQLException {
        String sql = "SELECT USERNAME, EXPIRES_AT, USED_AT FROM WL_PASSWORD_RESET_TOKENS WHERE TOKEN_HASH = ?";
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new ResetTokenRecord(rs.getString("USERNAME"),
                        rs.getTimestamp("EXPIRES_AT"), rs.getTimestamp("USED_AT"));
            }
        }
    }

    @Override
    public boolean consumeToken(String tokenHash, Timestamp now) throws SQLException {
        String sql = "UPDATE WL_PASSWORD_RESET_TOKENS SET USED_AT = ? "
                + "WHERE TOKEN_HASH = ? AND USED_AT IS NULL AND EXPIRES_AT > ?";
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, now);
            ps.setString(2, tokenHash);
            ps.setTimestamp(3, now);
            return ps.executeUpdate() == 1;
        }
    }

    @Override
    public void reactivateToken(String tokenHash) throws SQLException {
        String sql = "UPDATE WL_PASSWORD_RESET_TOKENS SET USED_AT = NULL WHERE TOKEN_HASH = ?";
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            ps.executeUpdate();
        }
    }

    @Override
    public void invalidateTokens(String username, Timestamp now) throws SQLException {
        String sql = "UPDATE WL_PASSWORD_RESET_TOKENS SET USED_AT = ? WHERE USERNAME = ? AND USED_AT IS NULL";
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, now);
            ps.setString(2, username);
            ps.executeUpdate();
        }
    }

    @Override
    public Timestamp latestTokenCreatedAt(String username) throws SQLException {
        String sql = "SELECT MAX(CREATED_AT) FROM WL_PASSWORD_RESET_TOKENS WHERE USERNAME = ?";
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getTimestamp(1) : null;
            }
        }
    }
}
