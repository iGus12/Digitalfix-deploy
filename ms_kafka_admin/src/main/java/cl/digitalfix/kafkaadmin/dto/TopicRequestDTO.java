package cl.digitalfix.kafkaadmin.dto;

import lombok.Data;
import java.util.Map;

@Data
public class TopicRequestDTO {
    private String name;
    private int partitions = 3;
    private short replicationFactor = 1; 
    private Map<String, String> configs; 
}