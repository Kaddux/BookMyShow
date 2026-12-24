package com.pm.bookmyshow.kafka;

import com.pm.bookmyshow.DTO.NotificationEventDTO;
import com.pm.bookmyshow.Exceptions.MailPreparationException;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

@Configuration
public class KafkaRetryDLQ {
    @Bean
    public DefaultErrorHandler notificationErrorHandler(
            KafkaTemplate<String, NotificationEventDTO> kafkaTemplate) {

        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        kafkaTemplate,
                        (record, exception) ->
                                new TopicPartition(
                                        record.topic() + "-dlt",
                                        -1
                                )
                );

        // Do not commit the failed offset if DLT publishing fails.
        recoverer.setFailIfSendResultIsError(true);

        // Retry 3 times after the initial attempt.
        ExponentialBackOffWithMaxRetries backOff =
                new ExponentialBackOffWithMaxRetries(3);

        backOff.setInitialInterval(1000L);
        backOff.setMultiplier(2.0);
        backOff.setMaxInterval(4000L);

        DefaultErrorHandler errorHandler =
                new DefaultErrorHandler(recoverer, backOff);

        // Invalid notification data should not be retried.
        errorHandler.addNotRetryableExceptions(
                IllegalArgumentException.class,
                MailPreparationException.class
        );

        return errorHandler;
    }
}
