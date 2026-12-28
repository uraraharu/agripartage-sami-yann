package fr.lns.agripartage.web.materiel;

import fr.lns.agripartage.api.materiel.MaterielDTO;
import fr.lns.agripartage.api.materiel.TypeMateriel;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Modèle de formulaire Thymeleaf pour la création et la modification d'un matériel.
 * Aucune règle ici : l'API contrôle toutes les valeurs (RG7 à RG15). L'état n'est pas dans le formulaire :
 * il change par l'action dédiée de la fiche.
 */
public class FormulaireMateriel {

    private String numInventaire;
    private TypeMateriel type;
    private String designation;
    private String marque;
    private String modele;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateAchat;

    private BigDecimal prixAchat;
    private Integer idCategorie;
    private Integer idResponsable;
    private Integer puissanceCh;
    private BigDecimal compteurHoraire;
    private String immatriculation;
    private BigDecimal largeurTravailM;
    private Integer puissanceMinCh;

    public static FormulaireMateriel depuis(MaterielDTO dto) {
        FormulaireMateriel formulaire = new FormulaireMateriel();
        formulaire.setNumInventaire(dto.numInventaire());
        formulaire.setType(dto.type());
        formulaire.setDesignation(dto.designation());
        formulaire.setMarque(dto.marque());
        formulaire.setModele(dto.modele());
        formulaire.setDateAchat(dto.dateAchat());
        formulaire.setPrixAchat(dto.prixAchat());
        formulaire.setIdCategorie(dto.idCategorie());
        formulaire.setIdResponsable(dto.idResponsable());
        formulaire.setPuissanceCh(dto.puissanceCh());
        formulaire.setCompteurHoraire(dto.compteurHoraire());
        formulaire.setImmatriculation(dto.immatriculation());
        formulaire.setLargeurTravailM(dto.largeurTravailM());
        formulaire.setPuissanceMinCh(dto.puissanceMinCh());
        return formulaire;
    }

    /** L'état n'est pas envoyé (null) : l'API l'ignore en création comme en modification. */
    public MaterielDTO versDto() {
        return new MaterielDTO(numInventaire, type, designation, marque, modele, dateAchat, prixAchat, null,
                idCategorie, idResponsable, puissanceCh, compteurHoraire, immatriculation, largeurTravailM,
                puissanceMinCh);
    }

    public boolean isAutomoteur() {
        return type == TypeMateriel.AUTOMOTEUR;
    }

    public String getNumInventaire() {
        return numInventaire;
    }

    public void setNumInventaire(String numInventaire) {
        this.numInventaire = numInventaire;
    }

    public TypeMateriel getType() {
        return type;
    }

    public void setType(TypeMateriel type) {
        this.type = type;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public String getMarque() {
        return marque;
    }

    public void setMarque(String marque) {
        this.marque = marque;
    }

    public String getModele() {
        return modele;
    }

    public void setModele(String modele) {
        this.modele = modele;
    }

    public LocalDate getDateAchat() {
        return dateAchat;
    }

    public void setDateAchat(LocalDate dateAchat) {
        this.dateAchat = dateAchat;
    }

    public BigDecimal getPrixAchat() {
        return prixAchat;
    }

    public void setPrixAchat(BigDecimal prixAchat) {
        this.prixAchat = prixAchat;
    }

    public Integer getIdCategorie() {
        return idCategorie;
    }

    public void setIdCategorie(Integer idCategorie) {
        this.idCategorie = idCategorie;
    }

    public Integer getIdResponsable() {
        return idResponsable;
    }

    public void setIdResponsable(Integer idResponsable) {
        this.idResponsable = idResponsable;
    }

    public Integer getPuissanceCh() {
        return puissanceCh;
    }

    public void setPuissanceCh(Integer puissanceCh) {
        this.puissanceCh = puissanceCh;
    }

    public BigDecimal getCompteurHoraire() {
        return compteurHoraire;
    }

    public void setCompteurHoraire(BigDecimal compteurHoraire) {
        this.compteurHoraire = compteurHoraire;
    }

    public String getImmatriculation() {
        return immatriculation;
    }

    public void setImmatriculation(String immatriculation) {
        this.immatriculation = immatriculation;
    }

    public BigDecimal getLargeurTravailM() {
        return largeurTravailM;
    }

    public void setLargeurTravailM(BigDecimal largeurTravailM) {
        this.largeurTravailM = largeurTravailM;
    }

    public Integer getPuissanceMinCh() {
        return puissanceMinCh;
    }

    public void setPuissanceMinCh(Integer puissanceMinCh) {
        this.puissanceMinCh = puissanceMinCh;
    }
}
