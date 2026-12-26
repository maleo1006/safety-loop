package com.anxun.safetyloop.messaging.consumer;

import com.anxun.safetyloop.messaging.config.RabbitMQConfig;
import com.anxun.safetyloop.messaging.event.HazardEvent;
import com.anxun.safetyloop.notification.NotificationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventConsumer {

    private final NotificationService notificationService;

    /**
     * 监听隐患通知队列。
     */
    @RabbitListener(queues = RabbitMQConfig.NOTIFICATION_QUEUE)
    public void consume(HazardEvent event) {

        log.info(
                "收到隐患事件，eventId={}, eventType={}, hazardId={}",
                event.eventId(),
                event.eventType(),
                event.hazardId()
        );

        // 调用 Service 处理。
        // 不要 catch 后吞掉异常。
        notificationService.handleEvent(event);

        log.info(
                "隐患事件消费完成，eventId={}",
                event.eventId()
        );
    }
}