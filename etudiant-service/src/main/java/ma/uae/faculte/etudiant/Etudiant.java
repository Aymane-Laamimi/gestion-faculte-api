package ma.uae.faculte.etudiant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "etudiants")
public class Etudiant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false)
    private String prenom;

    @Column(nullable = false, unique = true)
    private String cne;

    @Column(nullable = false)
    private Long filiereId;

    protected Etudiant() {
    }

    public Etudiant(String nom, String prenom, String cne, Long filiereId) {
        update(nom, prenom, cne, filiereId);
    }

    public void update(String nom, String prenom, String cne, Long filiereId) {
        this.nom = nom;
        this.prenom = prenom;
        this.cne = cne;
        this.filiereId = filiereId;
    }

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getCne() {
        return cne;
    }

    public Long getFiliereId() {
        return filiereId;
    }
}
