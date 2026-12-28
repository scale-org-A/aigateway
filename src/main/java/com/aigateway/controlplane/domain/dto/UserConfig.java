package com.aigateway.controlplane.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 정적 유저 정보 Config
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserConfig {
    /** 사용자 no */
    private String userNo;

    /** 사용자 accesskey ID */
    private String uakId;

    /** 사용자 키 이름 */
    private String userKeyName;

    /** accesskey 상태 */
    private String keyStatus;

    /** 허용된 AI 서비스 정보 LIST */
    private List<UserServiceAccess> allowedServices;
}
