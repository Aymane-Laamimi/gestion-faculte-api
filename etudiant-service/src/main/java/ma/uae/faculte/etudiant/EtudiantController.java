package ma.uae.faculte.etudiant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/etudiants")
public class EtudiantController {
    private final EtudiantService service;

    public EtudiantController(EtudiantService service) {
        this.service = service;
    }

    @GetMapping
    public List<EtudiantResponse> findAll() {
        return service.findAll().stream().map(EtudiantResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EtudiantResponse create(@Valid @RequestBody EtudiantRequest request) {
        return EtudiantResponse.from(service.create(request.nom(), request.prenom(), request.cne(), request.filiereId()));
    }

    @GetMapping("/{id}")
    public EtudiantResponse findById(@PathVariable Long id) {
        return EtudiantResponse.from(service.findById(id));
    }

    @PutMapping("/{id}")
    public EtudiantResponse update(@PathVariable Long id, @Valid @RequestBody EtudiantRequest request) {
        return EtudiantResponse.from(service.update(id, request.nom(), request.prenom(), request.cne(), request.filiereId()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    public record EtudiantRequest(@NotBlank @Size(max = 255) String nom,
                                   @NotBlank @Size(max = 255) String prenom,
                                   @NotBlank @Size(max = 255) String cne,
                                   @NotNull @Positive Long filiereId) {
    }

    public record EtudiantResponse(Long id, String nom, String prenom, String cne, FiliereResponse filiere) {
        private static EtudiantResponse from(EtudiantService.Fiche fiche) {
            Etudiant etudiant = fiche.etudiant();
            FiliereSnapshot filiere = fiche.filiere();
            return new EtudiantResponse(etudiant.getId(), etudiant.getNom(), etudiant.getPrenom(), etudiant.getCne(),
                    new FiliereResponse(filiere.getId(), filiere.getCode(), filiere.getLibelle(), filiere.isActive()));
        }
    }

    public record FiliereResponse(Long id, String code, String libelle, boolean active) {
    }
}
