package com.pm.bookmyshow.kafka;


import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Value("${notification.topic:NOTIFICATION-TOPIC}")
    private String notificationTopic;

    @Bean
    public NewTopic notificationDeadLetterTopic() {

        return TopicBuilder
                .name(notificationTopic + "-dlt")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Value("${audit.topic:audit-topic}")
    private String auditTopic;

    @Bean
    public NewTopic auditLogTopic() {
        return TopicBuilder.name(auditTopic)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic auditDeadLetterTopic() {
        return TopicBuilder.name(auditTopic + "-dlt")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
