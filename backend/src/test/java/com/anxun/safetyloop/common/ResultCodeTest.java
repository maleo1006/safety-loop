package com.anxun.safetyloop.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 错误码 → HTTP 状态码映射完整性（P0-4）。
 * 每个业务码都必须绑定语义化 HTTP 状态，不允许出现"业务错误返回 200"的漏网之鱼。
 */
class ResultCodeTest {

    @Test
    void 所有码都有明确的HTTP状态且不为200() {
        for (ResultCode rc : ResultCode.values()) {
            if (rc == ResultCode.SUCCESS) {
                continue;
            }
            assertThat(rc.getHttpStatus())
                    .as("错误码 %s(%s) 必须绑定非 200 的 HTTP 状态", rc.name(), rc.getCode())
                    .isIn(400, 401, 403, 404, 405, 409, 429, 500, 503);
        }
    }

    @Test
    void 关键语义映射() {
        assertThat(ResultCode.UNAUTHORIZED.getHttpStatus()).isEqualTo(401);
        assertThat(ResultCode.TOKEN_EXPIRED.getHttpStatus()).isEqualTo(401);
        assertThat(ResultCode.NO_PERMISSION.getHttpStatus()).isEqualTo(403);
        assertThat(ResultCode.PROJECT_NOT_FOUND.getHttpStatus()).isEqualTo(404);
        assertThat(ResultCode.HAZARD_NOT_FOUND.getHttpStatus()).isEqualTo(404);
        assertThat(ResultCode.HAZARD_STATE_NOT_ALLOWED.getHttpStatus()).isEqualTo(409);
        assertThat(ResultCode.URGE_TOO_FREQUENT.getHttpStatus()).isEqualTo(429);
        assertThat(ResultCode.SYSTEM_ERROR.getHttpStatus()).isEqualTo(500);
        assertThat(ResultCode.CACHE_UNAVAILABLE.getHttpStatus()).isEqualTo(503);
    }

    @Test
    void fromCode反查() {
        assertThat(ResultCode.fromCode(20001)).isEqualTo(ResultCode.UNAUTHORIZED);
        assertThat(ResultCode.fromCode(40004)).isEqualTo(ResultCode.HAZARD_NOT_FOUND);
        assertThat(ResultCode.fromCode(99999)).isNull();
    }
}
