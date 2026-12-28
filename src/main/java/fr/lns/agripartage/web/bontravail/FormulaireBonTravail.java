package fr.lns.agripartage.web.bontravail;

import fr.lns.agripartage.api.bontravail.BonTravailDTO;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Modèle de formulaire Thymeleaf pour la saisie et la correction d'un bon de travail.
 * Aucune règle ici : l'API contrôle tout (RG26 à RG35, RG37). Un champ texte laissé vide (réservation,
 * chauffeur) est envoyé tel quel : l'API le traite comme absent.
 */
public class FormulaireBonTravail {

    private String numBon;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateBon;

    private BigDecimal quantiteRealisee;
    private String communeTravail;
    private String observations;
    private BigDecimal compteurDepart;
    private BigDecimal compteurRetour;
    private String numInventaireMateriel;
    private Integer idRedacteur;
    private String numReservation;
    private String matriculeChauffeur;
    private BigDecimal heuresChauffeur;

    public static FormulaireBonTravail depuis(BonTravailDTO dto) {
        FormulaireBonTravail formulaire = new FormulaireBonTravail();
        formulaire.setNumBon(dto.numBon());
        formulaire.setDateBon(dto.dateBon());
        formulaire.setQuantiteRealisee(dto.quantiteRealisee());
        formulaire.setCommuneTravail(dto.communeTravail());
        formulaire.setObservations(dto.observations());
        formulaire.setCompteurDepart(dto.compteurDepart());
        formulaire.setCompteurRetour(dto.compteurRetour());
        formulaire.setNumInventaireMateriel(dto.numInventaireMateriel());
        formulaire.setIdRedacteur(dto.idRedacteur());
        formulaire.setNumReservation(dto.numReservation());
        formulaire.setMatriculeChauffeur(dto.matriculeChauffeur());
        formulaire.setHeuresChauffeur(dto.heuresChauffeur());
        return formulaire;
    }

    /** Les valeurs calculées (heures moteur, montant HT) et la facture ne sont pas envoyées : l'API les ignore. */
    public BonTravailDTO versDto() {
        return new BonTravailDTO(numBon, dateBon, quantiteRealisee, communeTravail, observations,
                compteurDepart, compteurRetour, numInventaireMateriel, idRedacteur, numReservation,
                matriculeChauffeur, heuresChauffeur, null, null, null);
    }

    public String getNumBon() {
        return numBon;
    }

    public void setNumBon(String numBon) {
        this.numBon = numBon;
    }

    public LocalDate getDateBon() {
        return dateBon;
    }

    public void setDateBon(LocalDate dateBon) {
        this.dateBon = dateBon;
    }

    public BigDecimal getQuantiteRealisee() {
        return quantiteRealisee;
    }

    public void setQuantiteRealisee(BigDecimal quantiteRealisee) {
        this.quantiteRealisee = quantiteRealisee;
    }

    public String getCommuneTravail() {
        return communeTravail;
    }

    public void setCommuneTravail(String communeTravail) {
        this.communeTravail = communeTravail;
    }

    public String getObservations() {
        return observations;
    }

    public void setObservations(String observations) {
        this.observations = observations;
    }

    public BigDecimal getCompteurDepart() {
        return compteurDepart;
    }

    public void setCompteurDepart(BigDecimal compteurDepart) {
        this.compteurDepart = compteurDepart;
    }

    public BigDecimal getCompteurRetour() {
        return compteurRetour;
    }

    public void setCompteurRetour(BigDecimal compteurRetour) {
        this.compteurRetour = compteurRetour;
    }

    public String getNumInventaireMateriel() {
        return numInventaireMateriel;
    }

    public void setNumInventaireMateriel(String numInventaireMateriel) {
        this.numInventaireMateriel = numInventaireMateriel;
    }

    public Integer getIdRedacteur() {
        return idRedacteur;
    }

    public void setIdRedacteur(Integer idRedacteur) {
        this.idRedacteur = idRedacteur;
    }

    public String getNumReservation() {
        return numReservation;
    }

    public void setNumReservation(String numReservation) {
        this.numReservation = numReservation;
    }

    public String getMatriculeChauffeur() {
        return matriculeChauffeur;
    }

    public void setMatriculeChauffeur(String matriculeChauffeur) {
        this.matriculeChauffeur = matriculeChauffeur;
    }

    public BigDecimal getHeuresChauffeur() {
        return heuresChauffeur;
    }

    public void setHeuresChauffeur(BigDecimal heuresChauffeur) {
        this.heuresChauffeur = heuresChauffeur;
    }
}
