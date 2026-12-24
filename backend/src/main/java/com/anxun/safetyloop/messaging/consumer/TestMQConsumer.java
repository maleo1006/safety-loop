package com.anxun.safetyloop.messaging.consumer;

import com.anxun.safetyloop.messaging.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class TestMQConsumer {

    @RabbitListener(queues = RabbitMQConfig.NOTIFICATION_QUEUE)
    public void receiveMessage(Object body) {
        System.out.println("MQ收到消息：" + body);
    }
}
