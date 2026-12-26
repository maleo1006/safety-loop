package com.anxun.safetyloop.messaging.outbox;

import com.anxun.safetyloop.messaging.event.HazardEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxEventService {

    private final OutboxEventMapper outboxEventMapper;
    private final ObjectMapper objectMapper;

    /**
     * 将业务事件写入 Outbox。
     *
     * MANDATORY：必须存在外层事务，并加入外层事务。
     * 不允许独立提交，不允许使用 REQUIRES_NEW。
     */
    @Transactional(
            propagation = Propagation.MANDATORY,
            rollbackFor = Exception.class
    )
    public void append(HazardEvent event) {
        log.info("业务事件写入 Outbox：{}", event);
        Objects.requireNonNull(event, "HazardEvent 不能为空");

        OutboxEvent row = new OutboxEvent();

        row.setEventId(event.eventId());
        row.setAggregateType("HAZARD");
        row.setAggregateId(event.hazardId());
        row.setProjectId(event.projectId());
        row.setEventType(event.eventType());

        // 将事件对象序列化成 JSON
        try {
            row.setPayload(objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Outbox 消息序列化失败", e);
        }

        row.setStatus(0);
        row.setRetryCount(0);
        row.setNextRetryAt(LocalDateTime.now());
        row.setLockedUntil(null);
        row.setLastError(null);
        row.setCreatedAt(LocalDateTime.now());
        row.setSentAt(null);

        // 数据库插入失败必须向外抛出，不能吞掉异常
        int rows = outboxEventMapper.insert(row);

        if (rows != 1) {
            throw new IllegalStateException("Outbox 事件写入失败");
        }
    }
}