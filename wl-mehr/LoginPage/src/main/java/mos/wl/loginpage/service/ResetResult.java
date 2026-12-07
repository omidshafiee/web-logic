package mos.wl.loginpage.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ResetResult {

    public enum Status { SUCCESS, INVALID_TOKEN, POLICY, MISMATCH, FAILED }

    private final Status status;
    private final List<String> errors;

    public ResetResult(Status status, List<String> errors) {
        this.status = status;
        this.errors = errors == null ? new ArrayList<String>() : errors;
    }

    public static ResetResult of(Status status) {
        return new ResetResult(status, Collections.<String>emptyList());
    }

    public Status getStatus() {
        return status;
    }

    public List<String> getErrors() {
        return errors;
    }
}
