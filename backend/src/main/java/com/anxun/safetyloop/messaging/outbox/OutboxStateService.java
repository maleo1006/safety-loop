package com.anxun.safetyloop.messaging.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxStateService {

    private final OutboxEventMapper outboxEventMapper;

    @Value("${app.outbox.lease-seconds:120}")
    private long leaseSeconds;

    @Value("${app.outbox.max-attempts:10}")
    private int maxAttempts;

    /**
     * 1. 领取一批待发送事件
     *
     * 必须保证：
     * 查询 + 设置 PROCESSING + 设置租约
     * 在同一个短事务中完成。
     */
    @Transactional(rollbackFor = Exception.class)
    public List<OutboxEvent> claimBatch(int limit) {

        if (limit <= 0) {
            throw new IllegalArgumentException("领取数量必须大于0");
        }

        // 查询可领取消息，底层使用 FOR UPDATE SKIP LOCKED
        List<OutboxEvent> events =
                outboxEventMapper.selectClaimableBatch(limit);

        if (events.isEmpty()) {
            return List.of();
        }

        // 提取事件 ID
        List<Long> ids = events.stream()
                .map(OutboxEvent::getId)
                .toList();

        // 设置租约截止时间
        LocalDateTime lockedUntil =
                LocalDateTime.now().plusSeconds(leaseSeconds);

        // 批量更新为 PROCESSING
        int updated = outboxEventMapper.markProcessing(
                ids,
                lockedUntil
        );

        // 必须全部更新成功，否则回滚整个领取事务
        if (updated != ids.size()) {
            throw new IllegalStateException(
                    "Outbox 批量领取失败，预期更新 "
                            + ids.size() + " 条，实际更新 " + updated + " 条"
            );
        }

        // 同步内存对象状态
        events.forEach(event -> {
            event.setStatus(3);
            event.setLockedUntil(lockedUntil);
        });

        return events;
    }

    /**
     * 2. 标记消息发送成功
     */
    @Transactional(rollbackFor = Exception.class)
    public void markSent(Long id) {

        int updated = outboxEventMapper.markSent(
                id,
                LocalDateTime.now()
        );

        if (updated != 1) {
            throw new IllegalStateException(
                    "Outbox 标记 SENT 失败，id=" + id
            );
        }
    }

    /**
     * 3. 处理消息发送失败
     *
     * 前 maxAttempts 次失败均按照指数退避重试。
     * 达到最大次数则进入 FAILED。
     */
    @Transactional(rollbackFor = Exception.class)
    public void markFailure(OutboxEvent event, Exception exception) {

        int currentRetry = event.getRetryCount() == null
                ? 0
                : event.getRetryCount();

        int nextAttempt = currentRetry + 1;

        String error = exception.getClass().getSimpleName()
                + ": " + exception.getMessage();

        if (error.length() > 1000) {
            error = error.substring(0, 1000);
        }

        int updated;

        if (nextAttempt >= maxAttempts) {

            // 达到最大次数，结束重试
            updated = outboxEventMapper.markFailed(
                    event.getId(),
                    error
            );

            log.error(
                    "Outbox 事件最终失败，eventId={}, attempts={}",
                    event.getEventId(),
                    nextAttempt
            );

        } else {

            // 指数退避：2、4、8、16、32、60 秒
            long delaySeconds = Math.min(
                    1L << Math.min(nextAttempt, 6),
                    60L
            );

            LocalDateTime nextRetryAt =
                    LocalDateTime.now().plusSeconds(delaySeconds);

            updated = outboxEventMapper.markRetry(
                    event.getId(),
                    nextRetryAt,
                    error
            );

            log.warn(
                    "Outbox 发送失败，准备重试，eventId={}, attempt={}, nextRetryAt={}",
                    event.getEventId(),
                    nextAttempt,
                    nextRetryAt
            );
        }

        if (updated != 1) {
            throw new IllegalStateException(
                    "更新 Outbox 失败状态失败，id=" + event.getId()
            );
        }
    }
}