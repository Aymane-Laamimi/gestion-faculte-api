package ma.uae.faculte.filiere;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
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
@RequestMapping("/api/filieres")
public class FiliereController {
    private final FiliereService service;

    public FiliereController(FiliereService service) {
        this.service = service;
    }

    @GetMapping
    public List<FiliereResponse> findAll() {
        return service.findAll().stream().map(FiliereResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FiliereResponse create(@Valid @RequestBody FiliereRequest request) {
        return FiliereResponse.from(service.create(request.code(), request.libelle()));
    }

    @GetMapping("/{id}")
    public FiliereResponse findById(@PathVariable Long id) {
        return FiliereResponse.from(service.findById(id));
    }

    @PutMapping("/{id}")
    public FiliereResponse update(@PathVariable Long id, @Valid @RequestBody FiliereRequest request) {
        return FiliereResponse.from(service.update(id, request.code(), request.libelle()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    public record FiliereRequest(@NotBlank @Size(max = 255) String code,
                                 @NotBlank @Size(max = 255) String libelle) {
    }

    public record FiliereResponse(Long id, String code, String libelle) {
        private static FiliereResponse from(Filiere filiere) {
            return new FiliereResponse(filiere.getId(), filiere.getCode(), filiere.getLibelle());
        }
    }
}
