package fr.lns.agripartage.api.salarie;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Salarié de la CUMA : chauffeur sur les bons de travail ou mécanicien sur les interventions (RG36 à RG38).
 * Le taux horaire de facturation, historisé par année, est porté par la classe d'association {@code TauxHoraire}.
 */
@Entity
@Table(name = "salarie")
public class Salarie {

    private static final int LONGUEUR_MAX_MATRICULE = 5;
    private static final int LONGUEUR_MAX_NOM = 50;
    private static final int LONGUEUR_MAX_PRENOM = 50;
    private static final Pattern FORMAT_MATRICULE = Pattern.compile("S\\d{2}");

    @Id
    @Column(name = "matricule", length = LONGUEUR_MAX_MATRICULE, nullable = false, updatable = false)
    private String matricule;

    @Column(name = "nom_salarie", length = LONGUEUR_MAX_NOM, nullable = false)
    private String nom;

    @Column(name = "prenom_salarie", length = LONGUEUR_MAX_PRENOM, nullable = false)
    private String prenom;

    @Column(name = "date_embauche")
    private LocalDate dateEmbauche;

    @Enumerated(EnumType.STRING)
    @Column(name = "poste", length = 25, nullable = false)
    private Poste poste;

    /** RG36 : un taux horaire par année, les anciens taux sont conservés. */
    @OneToMany(mappedBy = "salarie", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TauxHoraire> tauxHoraires = new ArrayList<>();

    /** Constructeur réservé à JPA. */
    protected Salarie() {
    }

    public Salarie(String matricule, String nom, String prenom, Poste poste) {
        this.matricule = validerMatricule(matricule);
        setNom(nom);
        setPrenom(prenom);
        setPoste(poste);
    }

    // ---------- Accesseurs ----------

    /** RG36 : le matricule identifie le salarié, il n'est jamais modifié. */
    public String getMatricule() {
        return matricule;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = texteObligatoire(nom, "Le nom du salarié", LONGUEUR_MAX_NOM);
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = texteObligatoire(prenom, "Le prénom du salarié", LONGUEUR_MAX_PRENOM);
    }

    /** Date d'embauche, facultative dans le dictionnaire des données. */
    public LocalDate getDateEmbauche() {
        return dateEmbauche;
    }

    public void setDateEmbauche(LocalDate dateEmbauche) {
        this.dateEmbauche = dateEmbauche;
    }

    public Poste getPoste() {
        return poste;
    }

    public void setPoste(Poste poste) {
        if (poste == null) {
            throw new IllegalArgumentException("Le poste du salarié est obligatoire");
        }
        this.poste = poste;
    }

    // ---------- Règles métier ----------

    /** RG37 : seul un chauffeur-mécanicien peut être chauffeur sur un bon de travail. */
    public boolean peutConduire() {
        return poste == Poste.CHAUFFEUR_MECANICIEN;
    }

    // ---------- Taux horaires ----------

    /** Taux horaires du salarié, du plus ancien au plus récent (liste non modifiable). */
    public List<TauxHoraire> getTauxHoraires() {
        return tauxHoraires.stream().sorted(Comparator.comparingInt(TauxHoraire::getAnnee)).toList();
    }

    /**
     * Enregistre le taux horaire du salarié pour une année (RG36) et maintient l'association des deux côtés.
     *
     * @throws IllegalArgumentException si l'année ou le taux horaire est invalide
     * @throws IllegalStateException    si le salarié a déjà un taux horaire pour cette année
     */
    public TauxHoraire ajouterTauxHoraire(int annee, BigDecimal tauxHoraire) {
        if (chercherTauxHoraire(annee) != null) {
            throw new IllegalStateException(
                    "Le salarié « " + matricule + " » a déjà un taux horaire pour l'année " + annee);
        }
        TauxHoraire taux = new TauxHoraire(this, annee, tauxHoraire);
        tauxHoraires.add(taux);
        return taux;
    }

    /**
     * Taux horaire à appliquer pour une année, par exemple celle d'un bon de travail (RG33, RG36).
     *
     * @throws IllegalStateException si aucun taux horaire n'a été enregistré pour cette année
     */
    public TauxHoraire tauxPour(int annee) {
        TauxHoraire taux = chercherTauxHoraire(annee);
        if (taux == null) {
            throw new IllegalStateException("Aucun taux horaire pour le salarié « " + matricule + " » en " + annee);
        }
        return taux;
    }

    private TauxHoraire chercherTauxHoraire(int annee) {
        return tauxHoraires.stream().filter(taux -> taux.getAnnee() == annee).findFirst().orElse(null);
    }

    // ---------- Validation ----------

    private static String validerMatricule(String matricule) {
        if (matricule == null || matricule.isBlank()) {
            throw new IllegalArgumentException("Le matricule du salarié est obligatoire");
        }
        String valeur = matricule.strip();
        if (!FORMAT_MATRICULE.matcher(valeur).matches()) {
            throw new IllegalArgumentException(
                    "Le matricule doit respecter le format SNN (S suivi de deux chiffres) : " + valeur);
        }
        return valeur;
    }

    private static String texteObligatoire(String texte, String libelleChamp, int longueurMax) {
        if (texte == null || texte.isBlank()) {
            throw new IllegalArgumentException(libelleChamp + " est obligatoire");
        }
        String valeur = texte.strip();
        if (valeur.length() > longueurMax) {
            throw new IllegalArgumentException(
                    libelleChamp + " ne doit pas dépasser " + longueurMax + " caractères");
        }
        return valeur;
    }

    // ---------- Identité ----------

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Salarie autre)) {
            return false;
        }
        return matricule != null && matricule.equals(autre.matricule);
    }

    @Override
    public int hashCode() {
        return Salarie.class.hashCode();
    }

    @Override
    public String toString() {
        return "Salarie{matricule='" + matricule + "', nom='" + nom + "', prenom='" + prenom
                + "', poste=" + poste + "}";
    }
}
