package com.campusfix.common.exception;

public class ResourceNotFoundException extends ApiException {

    public ResourceNotFoundException(String message) {
        super(ErrorCode.NOT_FOUND, message);
    }

    /** e.g. new ResourceNotFoundException("Department", 5) -> "Department not found with id 5" */
    public ResourceNotFoundException(String resource, Object id) {
        this(resource + " not found with id " + id);
    }
}
