package com.anxun.safetyloop.messaging.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;

@Configuration
@EnableRabbit
public class RabbitMQConfig {

    public static final String HAZARD_EXCHANGE = "safetyloop.hazard.exchange";
    public static final String NOTIFICATION_QUEUE = "notification.queue";
    public static final String DLX = "safetyloop.dlx";
    public static final String DLQ = "notification.dlq";
    public static final String DLQ_ROUTING_KEY = "notification.dead";

    @Bean
    public TopicExchange hazardExchange() {
        return new TopicExchange(HAZARD_EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(DLX, true, false);
    }

    @Bean
    public Queue notificationQueue() {
        return QueueBuilder.durable(NOTIFICATION_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX)
                .withArgument("x-dead-letter-routing-key", DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue notificationDlq() {
        return QueueBuilder.durable(DLQ).build();
    }

    @Bean
    public Binding notificationBinding(
            @Qualifier("notificationQueue")
            Queue notificationQueue,
            TopicExchange hazardExchange
    ) {

        return BindingBuilder.bind(notificationQueue)
                .to(hazardExchange)
                .with("hazard.#");
    }


    @Bean
    public Binding deadLetterBinding(
            @Qualifier("notificationDlq")
            Queue notificationDlq,
            DirectExchange deadLetterExchange
    ) {

        return BindingBuilder.bind(notificationDlq)
                .to(deadLetterExchange)
                .with(DLQ_ROUTING_KEY);
    }

    @Bean
    public Jackson2JsonMessageConverter jackson2JsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}