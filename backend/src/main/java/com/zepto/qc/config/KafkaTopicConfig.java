package com.zepto.qc.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;


@Configuration
public class KafkaTopicConfig {

    @Value("${app.kafka.topic.order-placed}")
    private String orderPlacedTopic;

    @Value("${app.kafka.topic.replenish-trigger}")
    private String replenishTriggerTopic;

    @Value("${app.kafka.topic.delivery-assignment}")
    private String deliveryAssignmentTopic;

    @Value("${app.kafka.partitions}")
    private int partitions;

    @Value("${app.kafka.replication-factor}")
    private short replicationFactor;

    @Bean
    public NewTopic orderPlacedTopic() {
        return TopicBuilder.name(orderPlacedTopic).partitions(partitions).replicas(replicationFactor).build();
    }

    @Bean
    public NewTopic replenishTriggerTopic() {
        return TopicBuilder.name(replenishTriggerTopic).partitions(partitions).replicas(replicationFactor).build();
    }

    @Bean
    public NewTopic deliveryAssignmentTopic() {
        return TopicBuilder.name(deliveryAssignmentTopic).partitions(partitions).replicas(replicationFactor).build();
    }
}
