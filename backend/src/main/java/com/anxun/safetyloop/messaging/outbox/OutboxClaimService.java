package com.anxun.safetyloop.messaging.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OutboxClaimService {

    private final OutboxEventMapper outboxEventMapper;

    @Transactional(rollbackFor = Exception.class)
    public List<OutboxEvent> claimBatch() {

        // 1. 查询并锁定可领取事件
        List<OutboxEvent> events =
                outboxEventMapper.selectClaimableBatch(50);

        if (events.isEmpty()) {
            return events;
        }

        // 2. 提取 ID
        List<Long> ids = events.stream()
                .map(OutboxEvent::getId)
                .toList();

        // 3. 设置租约
        LocalDateTime lockedUntil =
                LocalDateTime.now().plusSeconds(30);

        int updated = outboxEventMapper.markProcessing(
                ids, lockedUntil
        );

        // 4. 确保领取结果一致
        if (updated != ids.size()) {
            throw new IllegalStateException("Outbox 领取状态更新失败");
        }

        return events;
    }

}
