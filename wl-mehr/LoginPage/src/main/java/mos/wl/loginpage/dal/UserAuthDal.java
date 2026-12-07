package mos.wl.loginpage.dal;

import mos.wl.loginpage.model.ResetTokenRecord;
import mos.wl.loginpage.model.UserRecord;

import java.sql.SQLException;
import java.sql.Timestamp;

public interface UserAuthDal {

    /** @return the user or null when not found. */
    UserRecord findUser(String username) throws SQLException;

    /** Stores BCrypt hash in WL_USERS.APP_PASSWORD_HASH (null clears it). */
    void updatePasswordHash(String username, String bcryptHash) throws SQLException;

    void lockUser(String username, Timestamp until) throws SQLException;

    void unlockUser(String username) throws SQLException;

    void insertToken(String username, String tokenHash, Timestamp expiresAt, String requestIp) throws SQLException;

    /** @return token row or null. */
    ResetTokenRecord findToken(String tokenHash) throws SQLException;

    /** Atomically marks the token used. @return true only if it was unused and not expired. */
    boolean consumeToken(String tokenHash, Timestamp now) throws SQLException;

    /** Rollback helper for a failed reset. */
    void reactivateToken(String tokenHash) throws SQLException;

    /** Invalidates all unused tokens of the user. */
    void invalidateTokens(String username, Timestamp now) throws SQLException;

    /** @return creation time of the newest token of the user or null. */
    Timestamp latestTokenCreatedAt(String username) throws SQLException;
}
