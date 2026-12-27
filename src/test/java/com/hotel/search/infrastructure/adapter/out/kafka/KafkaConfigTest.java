package com.hotel.search.infrastructure.adapter.out.kafka;

import com.hotel.search.infrastructure.config.KafkaConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class KafkaConfigTest {

    private KafkaConfig kafkaConfig;

    @BeforeEach
    void setUp() {
        kafkaConfig = new KafkaConfig();
        ReflectionTestUtils.setField(kafkaConfig, "bootstrapServers", "localhost:9092");
        ReflectionTestUtils.setField(kafkaConfig, "groupId", "test-group");
        ReflectionTestUtils.setField(kafkaConfig, "searchTopic", "hotel_availability_searches");
        ReflectionTestUtils.setField(kafkaConfig, "searchDlqTopic", "hotel_availability_searches.DLT");
        ReflectionTestUtils.setField(kafkaConfig, "maxAttempts", 3L);
        ReflectionTestUtils.setField(kafkaConfig, "retryIntervalMs", 1000L);
    }

    @Test
    @DisplayName("producer should use acks=all and idempotent delivery")
    void producerFactoryShouldHaveCorrectOptimizedConfigs() {
        ProducerFactory<String, String> factory = kafkaConfig.producerFactory();
        Map<String, Object> props = factory.getConfigurationProperties();

        assertThat(props.get(ProducerConfig.ACKS_CONFIG)).isEqualTo("all");
        assertThat(props.get(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG)).isEqualTo(true);
        assertThat(props.get(ProducerConfig.LINGER_MS_CONFIG)).isEqualTo(5);
        assertThat(props.get(ProducerConfig.COMPRESSION_TYPE_CONFIG)).isEqualTo("snappy");
    }

    @Test
    @DisplayName("listener factory should initialize with error handler and virtual-thread executor")
    void kafkaListenerContainerFactoryShouldBeInitialized() {
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, String> template = mock(KafkaTemplate.class);
        DeadLetterPublishingRecoverer recoverer = kafkaConfig.deadLetterPublishingRecoverer(template);
        DefaultErrorHandler errorHandler = kafkaConfig.kafkaErrorHandler(recoverer);

        assertThat(errorHandler).isNotNull();
        assertThat(recoverer).isNotNull();

        var factory = kafkaConfig.kafkaListenerContainerFactory(errorHandler);
        assertThat(factory).isNotNull();
        assertThat(factory.getContainerProperties().getListenerTaskExecutor()).isNotNull();
    }

    @Test
    @DisplayName("main and DLQ topics should be declared")
    void topicsShouldBeDeclared() {
        assertThat(kafkaConfig.hotelSearchTopic().name()).isEqualTo("hotel_availability_searches");
        assertThat(kafkaConfig.hotelSearchDlqTopic().name()).isEqualTo("hotel_availability_searches.DLT");
    }
}