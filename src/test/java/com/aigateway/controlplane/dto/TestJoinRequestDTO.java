package com.aigateway.controlplane.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 회원가입 요청 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TestJoinRequestDTO {
    private String username;
    private String email;
    private String password;
}
