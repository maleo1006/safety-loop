package com.anxun.safetyloop.messaging.outbox;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Outbox 数据访问层。
 *
 * 负责：
 * 1. 查询可以投递的事件
 * 2. 领取事件并设置租约
 * 3. 标记发送成功
 * 4. 失败重试
 * 5. 超过最大重试次数后标记失败
 * 6. 回收过期租约
 */
@Mapper
public interface OutboxEventMapper extends BaseMapper<OutboxEvent> {

    /**
     * 1. 查询可以领取的事件。
     *
     * PENDING:
     * 已到达下次重试时间。
     *
     * PROCESSING:
     * 租约已经过期，允许其他 Relay 重新领取。
     *
     * FOR UPDATE SKIP LOCKED:
     * 多个 Relay 实例并发领取时，
     * 跳过其他事务已经锁定的记录。
     *
     * 注意：
     * 必须在事务中调用，并与 markProcessing
     * 在同一个事务里执行。
     */
    @Select("""
            SELECT *
            FROM outbox_event
            WHERE
                (
                    status = 0
                    AND next_retry_at <= NOW()
                )
                OR
                (
                    status = 3
                    AND (
                        locked_until IS NULL
                        OR locked_until < NOW()
                    )
                )
            ORDER BY id
            LIMIT #{limit}
            FOR UPDATE SKIP LOCKED
            """)
    List<OutboxEvent> selectClaimableBatch(
            @Param("limit") int limit
    );


    /**
     * 2. 批量标记为处理中。
     *
     * 设置租约截止时间，防止多个 Relay
     * 同时处理相同事件。
     */
    int markProcessing(
            @Param("ids") List<Long> ids,
            @Param("lockedUntil") LocalDateTime lockedUntil
    );


    /**
     * 3. 标记发送成功。
     *
     * 只有当前处于 PROCESSING 的事件
     * 才允许更新为 SENT。
     */
    @Update("""
            UPDATE outbox_event
            SET
                status = 1,
                sent_at = #{sentAt},
                locked_until = NULL,
                last_error = NULL
            WHERE id = #{id}
              AND status = 3
            """)
    int markSent(
            @Param("id") Long id,
            @Param("sentAt") LocalDateTime sentAt
    );


    /**
     * 4. 发送失败，安排下一次重试。
     *
     * retry_count 每次失败递增。
     * 清除租约，等待 next_retry_at 到达后重新领取。
     */
    @Update("""
            UPDATE outbox_event
            SET
                status = 0,
                retry_count = retry_count + 1,
                next_retry_at = #{nextRetryAt},
                locked_until = NULL,
                last_error = LEFT(#{error}, 1000)
            WHERE id = #{id}
              AND status = 3
            """)
    int markRetry(
            @Param("id") Long id,
            @Param("nextRetryAt") LocalDateTime nextRetryAt,
            @Param("error") String error
    );


    /**
     * 5. 超过最大重试次数，标记为 FAILED。
     *
     * 需要人工排查，不能无限重试。
     */
    @Update("""
            UPDATE outbox_event
            SET
                status = 2,
                retry_count = retry_count + 1,
                locked_until = NULL,
                last_error = LEFT(#{error}, 1000)
            WHERE id = #{id}
              AND status = 3
            """)
    int markFailed(
            @Param("id") Long id,
            @Param("error") String error
    );


    /**
     * 6. 回收过期的 PROCESSING 事件（可选）。
     *
     * 将租约过期的消息恢复为 PENDING。
     *
     * 注意：
     * selectClaimableBatch 已经能够直接领取
     * 租约过期的 PROCESSING 记录。
     * 因此正常流程不必额外调用此方法。
     */
    @Update("""
            UPDATE outbox_event
            SET
                status = 0,
                locked_until = NULL
            WHERE status = 3
              AND locked_until IS NOT NULL
              AND locked_until < NOW()
            """)
    int recoverExpiredProcessing();
}