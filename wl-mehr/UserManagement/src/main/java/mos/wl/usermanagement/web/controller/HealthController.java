package mos.wl.usermanagement.web.controller;


import mos.wl.usermanagement.dto.HealthStatusResponse;
import mos.wl.usermanagement.service.UmService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private final UmService umService;

    @Autowired
    public HealthController(@Qualifier("weblogicUmService") UmService umService) {
        this.umService = umService;
    }

    @GetMapping("/health")
    public ResponseEntity<HealthStatusResponse> health() {
        return readiness();
    }

    @GetMapping("/health/live")
    public ResponseEntity<HealthStatusResponse> liveness() {
        return ResponseEntity.ok(new HealthStatusResponse("UP", true));
    }

    @GetMapping("/health/ready")
    public ResponseEntity<HealthStatusResponse> readiness() {
        boolean backendAvailable = umService.isBackendAvailable();
        HealthStatusResponse response = new HealthStatusResponse(
                backendAvailable ? "UP" : "DEGRADED",
                backendAvailable
        );
        return ResponseEntity
                .status(backendAvailable ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE)
                .body(response);
    }
}
