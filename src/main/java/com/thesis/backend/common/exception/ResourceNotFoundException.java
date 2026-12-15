package com.thesis.backend.common.exception;

import java.util.Map;

public class ResourceNotFoundException extends AppException {

    public ResourceNotFoundException(String resource, Object id) {
        super(ErrorCode.RESOURCE_NOT_FOUND,
                "%s %s not found".formatted(resource, id),
                Map.of("resource", resource, "id", String.valueOf(id)));
    }
}
