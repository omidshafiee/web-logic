package mos.wl.usermanagement.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class GroupRequest {

    @NotBlank(message = "groupName is required")
    @Size(max = 128, message = "groupName must not exceed 128 characters")
    private String groupName;

    @Size(max = 512, message = "description must not exceed 512 characters")
    private String description;

    public GroupRequest() {
    }

    public GroupRequest(String groupName, String description) {
        this.groupName = groupName;
        this.description = description;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
