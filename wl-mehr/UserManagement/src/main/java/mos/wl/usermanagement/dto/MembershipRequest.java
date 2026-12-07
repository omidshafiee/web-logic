package mos.wl.usermanagement.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class MembershipRequest {

    @NotBlank(message = "groupName is required")
    @Size(max = 128, message = "groupName must not exceed 128 characters")
    private String groupName;

    @NotBlank(message = "username is required")
    @Size(max = 128, message = "username must not exceed 128 characters")
    private String username;

    public MembershipRequest() {
    }

    public MembershipRequest(String groupName, String username) {
        this.groupName = groupName;
        this.username = username;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}
