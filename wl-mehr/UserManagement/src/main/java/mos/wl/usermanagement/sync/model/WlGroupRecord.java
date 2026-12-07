package mos.wl.usermanagement.sync.model;

public class WlGroupRecord {

    private String groupName;
    private String description;
    private String status;
    private boolean showInUi = true;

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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isShowInUi() {
        return showInUi;
    }

    public void setShowInUi(boolean showInUi) {
        this.showInUi = showInUi;
    }
}
