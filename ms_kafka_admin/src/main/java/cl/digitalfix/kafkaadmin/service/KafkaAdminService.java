package cl.digitalfix.kafkaadmin.service;

import cl.digitalfix.kafkaadmin.dto.TopicRequestDTO;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.common.config.ConfigResource;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class KafkaAdminService {

    private final AdminClient adminClient;

    public void createTopic(TopicRequestDTO request) throws ExecutionException, InterruptedException {
        NewTopic newTopic = new NewTopic(
                request.getName(),
                request.getPartitions(),
                request.getReplicationFactor()
        );
        if (request.getConfigs() != null && !request.getConfigs().isEmpty()) {
            newTopic.configs(request.getConfigs());
        }
        adminClient.createTopics(Collections.singletonList(newTopic)).all().get();
    }

    public void initDigitalFixTopology(short replicationFactor) throws ExecutionException, InterruptedException {
        List<NewTopic> topics = List.of(
            new NewTopic("workorders.events", 3, replicationFactor)
                .configs(Map.of("cleanup.policy", "delete", "retention.ms", "604800000")), // 7 días
            new NewTopic("audit.timeline", 3, replicationFactor)
                .configs(Map.of("cleanup.policy", "compact,delete", "retention.ms", "2592000000")), // 30 días
            new NewTopic("workorders.events.DLT", 3, replicationFactor)
                .configs(Map.of("cleanup.policy", "delete", "retention.ms", "1209600000")), // 14 días
            new NewTopic("audit.timeline.DLT", 3, replicationFactor)
                .configs(Map.of("cleanup.policy", "delete", "retention.ms", "1209600000"))
        );
        adminClient.createTopics(topics).all().get();
    }

    public Set<String> listTopics() throws ExecutionException, InterruptedException {
        return adminClient.listTopics().names().get();
    }

    public Map<String, Object> describeTopic(String topicName) throws ExecutionException, InterruptedException {
        TopicDescription desc = adminClient.describeTopics(Collections.singletonList(topicName))
                .allTopicNames().get().get(topicName);
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("name", desc.name());
        info.put("internal", desc.isInternal());
        info.put("partitionsCount", desc.partitions().size());
        return info;
    }

    public void updateTopicConfig(String topicName, Map<String, String> newConfigs) throws ExecutionException, InterruptedException {
        ConfigResource resource = new ConfigResource(ConfigResource.Type.TOPIC, topicName);
        List<AlterConfigOp> ops = newConfigs.entrySet().stream()
                .map(entry -> new AlterConfigOp(
                        new ConfigEntry(entry.getKey(), entry.getValue()),
                        AlterConfigOp.OpType.SET))
                .collect(Collectors.toList());

        Map<ConfigResource, Collection<AlterConfigOp>> updateMap = Collections.singletonMap(resource, ops);
        adminClient.incrementalAlterConfigs(updateMap).all().get();
    }

    public void deleteTopic(String topicName) throws ExecutionException, InterruptedException {
        adminClient.deleteTopics(Collections.singletonList(topicName)).all().get();
    }

    
    public List<String> listConsumerGroups() throws ExecutionException, InterruptedException {
        return adminClient.listConsumerGroups().all().get().stream()
                .map(ConsumerGroupListing::groupId)
                .collect(Collectors.toList());
    }
}