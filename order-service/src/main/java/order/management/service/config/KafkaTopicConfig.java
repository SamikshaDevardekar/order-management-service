package order.management.service.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Value("${app.kafka.topics.order-events}")
    private String orderEventsTopic;

    @Value("${app.kafka.topics.order-events-dlt}")
    private String orderEventsDltTopic;

    @Value("${app.kafka.topics.partitions}")
    private int partitions;

    @Value("${app.kafka.topics.replication-factor}")
    private int replicationFactor;

    @Bean
    public NewTopic orderEventsTopic() {
        return TopicBuilder.name(orderEventsTopic)
                .partitions(partitions)
                .replicas(replicationFactor)
                .build();
    }

    @Bean
    public NewTopic orderEventsDltTopic() {
        return TopicBuilder.name(orderEventsDltTopic)
                .partitions(partitions)
                .replicas(replicationFactor)
                .build();
    }
}
