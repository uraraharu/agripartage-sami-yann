package fr.lns.agripartage.web.atelier;

import fr.lns.agripartage.api.intervention.InterventionDTO;
import fr.lns.agripartage.api.intervention.TypeIntervention;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Données saisies dans le formulaire de création ou modification d'une intervention. */
public class FormulaireIntervention {

    private String numFicheAtelier;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateIntervention;
    private TypeIntervention type;
    private BigDecimal dureeHeures;
    private String description;
    private String numInventaireMateriel;
    private String matriculeSalarie;
    private String numBonTravail;
    private BigDecimal montantFranchise;

    /** Prépare un formulaire prérempli à partir d'un DTO retourné par l'API. */
    public static FormulaireIntervention depuis(InterventionDTO dto) {
        FormulaireIntervention f = new FormulaireIntervention();
        f.setNumFicheAtelier(dto.numFicheAtelier());
        f.setDateIntervention(dto.dateIntervention());
        f.setType(dto.type());
        f.setDureeHeures(dto.dureeHeures());
        f.setDescription(dto.description());
        f.setNumInventaireMateriel(dto.numInventaireMateriel());
        f.setMatriculeSalarie(dto.matriculeSalarie());
        f.setNumBonTravail(dto.numBonTravail());
        f.setMontantFranchise(dto.montantFranchise());
        return f;
    }

    /** Convertit le formulaire en DTO pour la création. */
    public InterventionDTO versDto() {
        return versDto(numFicheAtelier);
    }

    /** Convertit le formulaire en DTO en imposant le numéro de fiche de l'URL pour la modification. */
    public InterventionDTO versDto(String numFicheUrl) {
        return new InterventionDTO(
                numFicheUrl,
                dateIntervention,
                type,
                dureeHeures,
                normaliserTexte(description),
                normaliserTexte(numInventaireMateriel),
                normaliserTexte(matriculeSalarie),
                normaliserTexte(numBonTravail),
                montantFranchise,
                null,
                null,
                null);
    }

    private static String normaliserTexte(String valeur) {
        return valeur != null && !valeur.isBlank() ? valeur.trim() : null;
    }

    public String getNumFicheAtelier() { return numFicheAtelier; }
    public void setNumFicheAtelier(String numFicheAtelier) { this.numFicheAtelier = numFicheAtelier; }
    public LocalDate getDateIntervention() { return dateIntervention; }
    public void setDateIntervention(LocalDate dateIntervention) { this.dateIntervention = dateIntervention; }
    public TypeIntervention getType() { return type; }
    public void setType(TypeIntervention type) { this.type = type; }
    public BigDecimal getDureeHeures() { return dureeHeures; }
    public void setDureeHeures(BigDecimal dureeHeures) { this.dureeHeures = dureeHeures; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getNumInventaireMateriel() { return numInventaireMateriel; }
    public void setNumInventaireMateriel(String numInventaireMateriel) { this.numInventaireMateriel = numInventaireMateriel; }
    public String getMatriculeSalarie() { return matriculeSalarie; }
    public void setMatriculeSalarie(String matriculeSalarie) { this.matriculeSalarie = matriculeSalarie; }
    public String getNumBonTravail() { return numBonTravail; }
    public void setNumBonTravail(String numBonTravail) { this.numBonTravail = numBonTravail; }
    public BigDecimal getMontantFranchise() { return montantFranchise; }
    public void setMontantFranchise(BigDecimal montantFranchise) { this.montantFranchise = montantFranchise; }
}
