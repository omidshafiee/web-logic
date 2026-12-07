package mos.wl.usermanagement.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class PasswordResetRequest {

    @NotBlank(message = "username is required")
    @Size(max = 128, message = "username must not exceed 128 characters")
    private String username;

    @NotBlank(message = "newPassword is required")
    @Size(min = 8, max = 128, message = "newPassword must be between 8 and 128 characters")
    private String newPassword;

    public PasswordResetRequest() {
    }

    public PasswordResetRequest(String username, String newPassword) {
        this.username = username;
        this.newPassword = newPassword;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
}
