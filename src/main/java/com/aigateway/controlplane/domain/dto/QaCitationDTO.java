package com.aigateway.controlplane.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QaCitationDTO {
    private String chunkId;
    private String documentId;
    private BigDecimal score;
    private Integer page;
    private Integer slide;
    private String sheet;
    private String sourceUri;
    private String snippet;
}
