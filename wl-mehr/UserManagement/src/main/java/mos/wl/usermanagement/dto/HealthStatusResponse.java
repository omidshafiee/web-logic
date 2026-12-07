package mos.wl.usermanagement.dto;

public class HealthStatusResponse {

    private String status;
    private boolean backendAvailable;

    public HealthStatusResponse() {
    }

    public HealthStatusResponse(String status, boolean backendAvailable) {
        this.status = status;
        this.backendAvailable = backendAvailable;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isBackendAvailable() {
        return backendAvailable;
    }

    public void setBackendAvailable(boolean backendAvailable) {
        this.backendAvailable = backendAvailable;
    }
}
