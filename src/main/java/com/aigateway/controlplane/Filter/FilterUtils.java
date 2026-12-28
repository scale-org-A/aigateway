package com.aigateway.controlplane.Filter;

public final class FilterUtils {

    private FilterUtils() {
    }

    public static boolean shouldSkipFilter(String path) {
        return path.startsWith("/actuator")
                || path.startsWith("/health")
                || path.startsWith("/actuator/health");
    }
}
