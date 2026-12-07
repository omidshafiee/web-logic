package mos.wl.usermanagement.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class ChangePasswordRequest {

    @NotBlank(message = "username is required")
    @Size(max = 128, message = "username must not exceed 128 characters")
    private String username;

    @NotBlank(message = "oldPassword is required")
    @Size(min = 8, max = 128, message = "oldPassword must be between 8 and 128 characters")
    private String oldPassword;

    @NotBlank(message = "newPassword is required")
    @Size(min = 8, max = 128, message = "newPassword must be between 8 and 128 characters")
    private String newPassword;

    public ChangePasswordRequest() {
    }

    public ChangePasswordRequest(String username, String oldPassword, String newPassword) {
        this.username = username;
        this.oldPassword = oldPassword;
        this.newPassword = newPassword;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getOldPassword() {
        return oldPassword;
    }

    public void setOldPassword(String oldPassword) {
        this.oldPassword = oldPassword;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
}
