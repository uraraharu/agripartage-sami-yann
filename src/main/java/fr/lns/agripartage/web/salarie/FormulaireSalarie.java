package fr.lns.agripartage.web.salarie;

import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.SalarieDTO;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Modèle de formulaire Thymeleaf pour la création et la modification d'un salarié. */
public class FormulaireSalarie {

    private String matricule;
    private String nom;
    private String prenom;
    private Poste poste;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateEmbauche;

    public static FormulaireSalarie depuis(SalarieDTO dto) {
        FormulaireSalarie f = new FormulaireSalarie();
        f.setMatricule(dto.matricule());
        f.setNom(dto.nom());
        f.setPrenom(dto.prenom());
        f.setPoste(dto.poste());
        f.setDateEmbauche(dto.dateEmbauche());
        return f;
    }

    public SalarieDTO versDto() {
        return new SalarieDTO(matricule, nom, prenom, poste, dateEmbauche, false);
    }

    public String getMatricule() {
        return matricule;
    }

    public void setMatricule(String matricule) {
        this.matricule = matricule;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public Poste getPoste() {
        return poste;
    }

    public void setPoste(Poste poste) {
        this.poste = poste;
    }

    public LocalDate getDateEmbauche() {
        return dateEmbauche;
    }

    public void setDateEmbauche(LocalDate dateEmbauche) {
        this.dateEmbauche = dateEmbauche;
    }
}
