package ma.uae.faculte.etudiant;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class EtudiantService {
    private final EtudiantRepository etudiants;
    private final FiliereSnapshotRepository filieres;

    public EtudiantService(EtudiantRepository etudiants, FiliereSnapshotRepository filieres) {
        this.etudiants = etudiants;
        this.filieres = filieres;
    }

    @Transactional
    public Fiche create(String nom, String prenom, String cne, Long filiereId) {
        FiliereSnapshot filiere = requireActiveFiliere(filiereId);
        return new Fiche(save(new Etudiant(nom, prenom, cne, filiereId)), filiere);
    }

    @Transactional
    public Fiche update(Long id, String nom, String prenom, String cne, Long filiereId) {
        Etudiant etudiant = requireEtudiant(id);
        FiliereSnapshot filiere = requireActiveFiliere(filiereId);
        etudiant.update(nom, prenom, cne, filiereId);
        return new Fiche(save(etudiant), filiere);
    }

    @Transactional(readOnly = true)
    public List<Fiche> findAll() {
        List<Etudiant> liste = etudiants.findAll(Sort.by("id"));
        List<Long> filiereIds = liste.stream().map(Etudiant::getFiliereId).distinct().toList();
        Map<Long, FiliereSnapshot> projection = filieres.findAllById(filiereIds).stream()
                .collect(Collectors.toMap(FiliereSnapshot::getId, Function.identity()));
        return liste.stream().map(etudiant -> {
            FiliereSnapshot filiere = projection.get(etudiant.getFiliereId());
            if (filiere == null) {
                throw filiereNonSynchronisee();
            }
            return new Fiche(etudiant, filiere);
        }).toList();
    }

    @Transactional
    public void delete(Long id) {
        etudiants.delete(requireEtudiant(id));
    }

    @Transactional(readOnly = true)
    public Fiche findById(Long id) {
        Etudiant etudiant = requireEtudiant(id);
        return new Fiche(etudiant, findFiliere(etudiant.getFiliereId()));
    }

    private Etudiant save(Etudiant etudiant) {
        try {
            return etudiants.saveAndFlush(etudiant);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "CNE déjà utilisé", exception);
        }
    }

    private Etudiant requireEtudiant(Long id) {
        return etudiants.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Étudiant introuvable"));
    }

    private FiliereSnapshot requireActiveFiliere(Long id) {
        FiliereSnapshot filiere = findFiliere(id);
        if (!filiere.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Filière inactive");
        }
        return filiere;
    }

    private FiliereSnapshot findFiliere(Long id) {
        return filieres.findById(id)
                .orElseThrow(this::filiereNonSynchronisee);
    }

    private ResponseStatusException filiereNonSynchronisee() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Filière non synchronisée");
    }

    public record Fiche(Etudiant etudiant, FiliereSnapshot filiere) {
    }
}
