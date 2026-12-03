package com.campusfix.common.exception;

public class ResourceInUseException extends ApiException {

    public ResourceInUseException(String message) {
        super(ErrorCode.RESOURCE_IN_USE, message);
    }
}
