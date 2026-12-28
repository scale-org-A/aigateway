package com.aigateway.controlplane.domain.dto;

import com.aigateway.controlplane.domain.entity.UserTokenContext;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 검증된 사용자 Context
 * ValidationService에서 User API Key를 검증한 후 생성됩니다.
 * Service Layer 전반에서 사용자 정보를 전달하는 용도로 사용됩니다.
 *
 * 정적 userConfig 와 동적 TokenBalance로 구성
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserContext {

    /** static 사용자 정보 */
    private UserConfig userConfig;

    /** Dynamic 사용자 정보 */
    private UserTokenContext tokenContext;
}
