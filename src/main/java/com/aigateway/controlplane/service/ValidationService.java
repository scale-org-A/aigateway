package com.aigateway.controlplane.service;

import com.aigateway.controlplane.domain.dto.UserConfig;
import com.aigateway.controlplane.domain.dto.UserContext;
import com.aigateway.controlplane.domain.dto.UserServiceAccess;
import com.aigateway.controlplane.exception.BizException;
import com.aigateway.controlplane.exception.ClientErrorCode;
import com.aigateway.controlplane.exception.ServerErrorCode;
import com.aigateway.controlplane.redis.repository.RedisRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.stream.Collectors;

/**
 * User API Key 검증 서비스 (Reactive)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ValidationService {

    private final RedisRepository repository;

    /**
     * User API Key를 검증하고 UserContext를 반환합니다.
     *
     * @param userConfig 정적 스냅샷
     * @param requestedAiService 요청 모델명
     * @return ValidationResult (UserContext + PromptTemplateDTO)
     */
    public Mono<UserContext> validateAndGetUserContext(UserConfig userConfig, String requestedAiService) {
        return validateAndGetUserContext(userConfig, requestedAiService, true);
    }

    /**
     * @param checkServiceAccess false면 서비스 ACL({@link ClientErrorCode#SERVICE_ACCESS_DENIED})을 생략한다.
     *                           RAG 임베딩·그래프 인덱싱처럼 과금만 UAK로 하고 제공자 ACL은 플랫폼이 담당하는 호출용.
     */
    public Mono<UserContext> validateAndGetUserContext(
            UserConfig userConfig,
            String requestedAiService,
            boolean checkServiceAccess
    ) {
        // 1️⃣ 통합 유저 스냅샷 생성
        return buildUserTotalSnapshot(userConfig)
                // 2️⃣ 유저 정보를 가지고 다음 단계 체인 연결
                .flatMap(userContext ->
                        // 3️⃣ 토큰 잔액 확인
                        checkTokenBalance(userContext)
                                // 4️⃣ 다음으로 모델 접근 권한 확인(선택)
                                .then(checkServiceAccess
                                        ? checkModelPermission(userContext, requestedAiService)
                                        : Mono.<Void>empty())
                                // 5️⃣ 모든 검증이 끝난 뒤 다시 userContext 반환
                                .thenReturn(userContext)
                );
    }

    // 1. Static Snapshot + 동적 토큰정보 → 통합 UserContext
    private Mono<UserContext> buildUserTotalSnapshot(UserConfig staticSnapshot) {
        if (staticSnapshot == null) {
            log.warn("Static snapshot is null");
            return Mono.error(new BizException(ClientErrorCode.INVALID_API_KEY));
        }

        return repository.findUserTokenBalance(staticSnapshot.getUserNo())
                .onErrorResume(error -> {
                    log.error("Redis 토큰 조회 실패: userNo={}", staticSnapshot.getUserNo(), error);
                    return Mono.error(new BizException(ServerErrorCode.REDIS_CONNECTION_ERROR, error));
                })
                .switchIfEmpty(Mono.error(
                        new BizException(ServerErrorCode.USER_TOKEN_NOT_FOUND)
                ))
                .map(tokenContext -> UserContext.builder()
                        .userConfig(staticSnapshot)
                        .tokenContext(tokenContext)
                        .build())
                .doOnNext(ctx -> log.debug("UserContext 통합 완료: userNo={}, balance={}",
                        ctx.getUserConfig().getUserNo(),
                        ctx.getTokenContext().getTokenBalance()))
                .doOnError(BizException.class, e ->
                        log.error("UserContext 생성 실패: userNo={}", staticSnapshot.getUserNo(), e)
                );
    }


    // 2. 사용 가능 토큰 검증
    private Mono<Void> checkTokenBalance(UserContext userContext) {
        long remainingTokens = userContext.getTokenContext().getTokenBalance();

        if (remainingTokens <= 0) {
            return Mono.error(new BizException(ClientErrorCode.INSUFFICIENT_TOKEN));
        }
        return Mono.empty();
    }

    // 3. AI 서비스 사용 가능 검증
    private Mono<Void> checkModelPermission(UserContext userContext, String requestedAiService) {
        List<UserServiceAccess> services = userContext.getUserConfig().getAllowedServices();
        boolean hasAccess = services.stream()
                .anyMatch(service -> service.getServiceName().equalsIgnoreCase(requestedAiService));

        if (!hasAccess) {
            log.debug("Service access denied: service={}, allowed services={}",
                    requestedAiService,
                    services.stream().map(UserServiceAccess::getServiceName).collect(Collectors.toList()));
            return Mono.error(new BizException(ClientErrorCode.SERVICE_ACCESS_DENIED));
        }
        return Mono.empty();
    }

}
