package com.aigateway.controlplane.domain.enums;

public enum TokenAllocationStatus {
    PLANNED,   // 오늘 < start_date
    ACTIVE,    // start_date <= 오늘 <= end_date
    EXPIRED    // 오늘 > end_date
}
