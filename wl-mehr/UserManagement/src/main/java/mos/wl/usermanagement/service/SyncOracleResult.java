package mos.wl.usermanagement.service;

public class SyncOracleResult {

    private int usersSynced;
    private int groupsSynced;
    private int rolesSynced;
    private int membershipsSynced;

    public SyncOracleResult() {
    }

    public SyncOracleResult(int usersSynced, int groupsSynced, int rolesSynced, int membershipsSynced) {
        this.usersSynced = usersSynced;
        this.groupsSynced = groupsSynced;
        this.rolesSynced = rolesSynced;
        this.membershipsSynced = membershipsSynced;
    }

    public int getUsersSynced() {
        return usersSynced;
    }

    public void setUsersSynced(int usersSynced) {
        this.usersSynced = usersSynced;
    }

    public int getGroupsSynced() {
        return groupsSynced;
    }

    public void setGroupsSynced(int groupsSynced) {
        this.groupsSynced = groupsSynced;
    }

    public int getRolesSynced() {
        return rolesSynced;
    }

    public void setRolesSynced(int rolesSynced) {
        this.rolesSynced = rolesSynced;
    }

    public int getMembershipsSynced() {
        return membershipsSynced;
    }

    public void setMembershipsSynced(int membershipsSynced) {
        this.membershipsSynced = membershipsSynced;
    }
}
