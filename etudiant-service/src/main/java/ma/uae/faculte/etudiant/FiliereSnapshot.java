package ma.uae.faculte.etudiant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "filieres_snapshot")
public class FiliereSnapshot {
    @Id
    private Long id;

    @Column(nullable = false)
    private String code;

    @Column(nullable = false)
    private String libelle;

    @Column(nullable = false)
    private boolean active;

    protected FiliereSnapshot() {
    }

    public FiliereSnapshot(Long id, String code, String libelle, boolean active) {
        this.id = id;
        this.code = code;
        this.libelle = libelle;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getLibelle() {
        return libelle;
    }

    public boolean isActive() {
        return active;
    }
}
