package ma.uae.faculte.filiere;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class FiliereService {
    private final FiliereRepository repository;
    private final ApplicationEventPublisher events;

    public FiliereService(FiliereRepository repository, ApplicationEventPublisher events) {
        this.repository = repository;
        this.events = events;
    }

    @Transactional
    public Filiere create(String code, String libelle) {
        Filiere filiere = save(new Filiere(code, libelle));
        publish("CREATED", filiere);
        return filiere;
    }

    @Transactional
    public Filiere update(Long id, String code, String libelle) {
        Filiere filiere = findById(id);
        filiere.update(code, libelle);
        save(filiere);
        publish("UPDATED", filiere);
        return filiere;
    }

    @Transactional
    public void delete(Long id) {
        Filiere filiere = findById(id);
        repository.delete(filiere);
        publish("DELETED", filiere);
    }

    @Transactional(readOnly = true)
    public List<Filiere> findAll() {
        return repository.findAll(Sort.by("id"));
    }

    @Transactional(readOnly = true)
    public Filiere findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Filière introuvable"));
    }

    private Filiere save(Filiere filiere) {
        try {
            return repository.saveAndFlush(filiere);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Code de filière déjà utilisé", exception);
        }
    }

    private void publish(String type, Filiere filiere) {
        events.publishEvent(new FiliereEvent(type, filiere.getId(), filiere.getCode(), filiere.getLibelle(), Instant.now()));
    }
}
