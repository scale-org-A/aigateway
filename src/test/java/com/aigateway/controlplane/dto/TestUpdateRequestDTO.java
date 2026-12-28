package com.aigateway.controlplane.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 회원정보 수정 요청 DTO (전체 수정용)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TestUpdateRequestDTO {
    private String username;
    private String email;
    private String password;
}

