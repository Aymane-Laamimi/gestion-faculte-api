package ma.uae.faculte.etudiant;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class FiliereEventListener {
    private static final Logger log = LoggerFactory.getLogger(FiliereEventListener.class);

    private final FiliereSnapshotRepository repository;
    private final ObjectMapper json;

    public FiliereEventListener(FiliereSnapshotRepository repository, ObjectMapper json) {
        this.repository = repository;
        this.json = json;
    }

    @KafkaListener(topics = "faculte.filieres.v1")
    public void consume(String message) throws JsonProcessingException {
        FiliereEvent event = json.readValue(message, FiliereEvent.class);
        boolean active = switch (event.type()) {
            case "CREATED", "UPDATED" -> true;
            case "DELETED" -> false;
            default -> throw new IllegalArgumentException("Type d’événement filière non pris en charge : " + event.type());
        };
        repository.save(new FiliereSnapshot(event.id(), event.code(), event.libelle(), active));
        log.info("Projection filière {} id={} code={} active={}", event.type(), event.id(), event.code(), active);
    }

    private record FiliereEvent(String type, Long id, String code, String libelle, Instant occurredAt) {
    }
}
