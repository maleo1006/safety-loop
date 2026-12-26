package com.anxun.safetyloop.messaging.outbox;

import com.anxun.safetyloop.messaging.config.RabbitMQConfig;
import com.anxun.safetyloop.messaging.event.HazardEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private final OutboxStateService outboxStateService;

    private final RabbitTemplate rabbitTemplate;

    private final ObjectMapper objectMapper;

    @Value("${app.outbox.batch-size:10}")
    private int batchSize;

    @Value("${app.outbox.confirm-timeout-ms:5000}")
    private long confirmTimeoutMs;


    /**
     * 定时扫描 Outbox。
     *
     * fixedDelay：
     * 上一次 poll 执行结束后，等待指定时间再执行下一次。
     */
    @Scheduled(fixedDelayString =
            "${app.outbox.poll-interval-ms:2000}")
    public void poll() {

        List<OutboxEvent> events;

        // 第一步：从数据库领取待发送消息
        try {
            events = outboxStateService.claimBatch(batchSize);
        } catch (Exception e) {
            log.error("Outbox 批量领取失败", e);
            return;
        }

        if (events.isEmpty()) {
            return;
        }

        log.info("Outbox 本次领取 {} 条消息", events.size());

        // 第二步：逐条发送消息
        for (OutboxEvent event : events) {
            try {
                // 反序列化事件 JSON
                HazardEvent hazardEvent = objectMapper.readValue(
                        event.getPayload(),
                        HazardEvent.class
                );

                // 检查事件身份一致性
                if (!Objects.equals(
                        event.getEventId(),
                        hazardEvent.eventId()
                )) {
                    throw new IllegalStateException(
                            "Outbox eventId 与 payload 不一致"
                    );
                }

                if (!Objects.equals(
                        event.getEventType(),
                        hazardEvent.eventType()
                )) {
                    throw new IllegalStateException(
                            "Outbox eventType 与 payload 不一致"
                    );
                }

                // 第三步：发送并等待 Broker 确认
                publishAndConfirm(event, hazardEvent);

                // 第四步：确认成功后才标记 SENT
                outboxStateService.markSent(event.getId());

                log.info(
                        "Outbox 消息投递成功，eventId={}, eventType={}",
                        event.getEventId(),
                        event.getEventType()
                );
            } catch (InterruptedException e) {
                // 中断时不丢弃事件。
                // 如果 Broker 已经收到，结果可能未知，之后允许重新投递。
                markFailureSafely(event, e);
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                log.error(
                        "Outbox 消息投递失败，eventId={}",
                        event.getEventId(),
                        e
                );
                markFailureSafely(event, e);
            }
        }
    }


    /**
     * RabbitMQ 发布消息并等待 Publisher Confirm。
     */
    private void publishAndConfirm(
            OutboxEvent outboxEvent,
            HazardEvent event
    ) throws Exception {

        // 使用唯一 eventId 进行消息关联
        CorrelationData correlationData =
                new CorrelationData(event.eventId());

        // 发送消息
        rabbitTemplate.convertAndSend(
                // Exchange
                RabbitMQConfig.HAZARD_EXCHANGE,
                // Routing Key
                event.eventType(),
                // 消息对象
                event,
                // 消息属性
                message -> {
                    // 持久化消息
                    message.getMessageProperties()
                            .setDeliveryMode(
                                    MessageDeliveryMode.PERSISTENT
                            );
                    // 设置 RabbitMQ Message ID
                    message.getMessageProperties()
                            .setMessageId(event.eventId());
                    return message;
                },
                // Publisher Confirm 关联数据
                correlationData
        );

        // 等待 Broker 确认
        CorrelationData.Confirm confirm =
                correlationData.getFuture().get(
                        confirmTimeoutMs,
                        TimeUnit.MILLISECONDS
                );

        // 1. 检查 NACK
        if (!confirm.isAck()) {
            throw new IllegalStateException(
                    "RabbitMQ NACK: " + confirm.getReason()
            );
        }

        // 2. 检查 Publisher Return
        // 有 ACK 不代表一定路由成功
        var returned = correlationData.getReturned();

        if (returned != null) {

            throw new IllegalStateException(
                    "RabbitMQ 消息未成功路由，replyCode="
                            + returned.getReplyCode()
                            + ", replyText="
                            + returned.getReplyText()
                            + ", exchange="
                            + returned.getExchange()
                            + ", routingKey="
                            + returned.getRoutingKey()
            );
        }

        // 执行到这里：
        // Confirm ACK = true
        // Return = null
        // 可以认为 Broker 已确认接收且消息成功路由
    }


    /**
     * 安全更新失败状态。
     *
     * 如果数据库更新失败，消息仍保持 PROCESSING。
     * 等租约过期后，下一轮扫描可以重新领取。
     */
    private void markFailureSafely(
            OutboxEvent event,
            Exception exception
    ) {

        try {

            outboxStateService.markFailure(event, exception);

        } catch (Exception stateException) {

            log.error(
                    "更新 Outbox 失败状态也失败，eventId={}，等待租约回收",
                    event.getEventId(),
                    stateException
            );
        }
    }
}