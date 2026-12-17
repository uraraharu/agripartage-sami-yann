package fr.lns.agripartage.api.personne;

import fr.lns.agripartage.api.exploitation.Exploitation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.regex.Pattern;

/**
 * Personne associée ou utilisatrice rattachée à une unique exploitation agricole (RG4).
 * Au plus une personne par exploitation est désignée représentante auprès de la CUMA (RG5).
 */
@Entity
@Table(name = "personne")
public class Personne {

    private static final int LONGUEUR_MAX_NOM = 50;
    private static final int LONGUEUR_MAX_PRENOM = 50;
    private static final int LONGUEUR_MAX_TEL = 15;
    private static final int LONGUEUR_MAX_EMAIL = 100;
    private static final Pattern FORMAT_TEL = Pattern.compile("\\+?[0-9][0-9 .-]*");
    private static final Pattern FORMAT_EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_personne", nullable = false, updatable = false)
    private Integer id;

    @Column(name = "nom_personne", length = LONGUEUR_MAX_NOM, nullable = false)
    private String nom;

    @Column(name = "prenom_personne", length = LONGUEUR_MAX_PRENOM, nullable = false)
    private String prenom;

    @Column(name = "tel_portable", length = LONGUEUR_MAX_TEL)
    private String telPortable;

    @Column(name = "email_personne", length = LONGUEUR_MAX_EMAIL, unique = true)
    private String email;

    @Column(name = "est_representant", nullable = false)
    private boolean estRepresentant;

    /** RG4 : une personne travaille pour une seule exploitation. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "siret", nullable = false)
    private Exploitation exploitation;

    /** Constructeur réservé à JPA. */
    protected Personne() {
    }

    public Personne(String nom, String prenom, Exploitation exploitation) {
        setNom(nom);
        setPrenom(prenom);
        setExploitation(exploitation);
        this.estRepresentant = false;
    }

    // ---------- Accesseurs ----------

    public Integer getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = texteObligatoire(nom, "Le nom de la personne", LONGUEUR_MAX_NOM);
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = texteObligatoire(prenom, "Le prénom de la personne", LONGUEUR_MAX_PRENOM);
    }

    public String getTelPortable() {
        return telPortable;
    }

    /** Numéro de téléphone facultatif : null ou blanc efface la valeur. */
    public void setTelPortable(String telPortable) {
        if (telPortable == null || telPortable.isBlank()) {
            this.telPortable = null;
            return;
        }
        String valeur = telPortable.strip();
        if (valeur.length() > LONGUEUR_MAX_TEL) {
            throw new IllegalArgumentException(
                    "Le numéro de téléphone portable ne doit pas dépasser " + LONGUEUR_MAX_TEL + " caractères");
        }
        if (!FORMAT_TEL.matcher(valeur).matches()) {
            throw new IllegalArgumentException("Le format du téléphone portable est invalide");
        }
        this.telPortable = valeur;
    }

    public String getEmail() {
        return email;
    }

    /** Adresse mail facultative : null ou blanc efface la valeur. */
    public void setEmail(String email) {
        if (email == null || email.isBlank()) {
            this.email = null;
            return;
        }
        String valeur = email.strip();
        if (valeur.length() > LONGUEUR_MAX_EMAIL) {
            throw new IllegalArgumentException(
                    "L'adresse mail ne doit pas dépasser " + LONGUEUR_MAX_EMAIL + " caractères");
        }
        if (!FORMAT_EMAIL.matcher(valeur).matches()) {
            throw new IllegalArgumentException("L'adresse mail n'a pas un format valide");
        }
        this.email = valeur;
    }

    /** RG5 : indique si cette personne est la représentante de son exploitation auprès de la CUMA. */
    public boolean isEstRepresentant() {
        return estRepresentant;
    }

    public void setEstRepresentant(boolean estRepresentant) {
        if (estRepresentant && this.exploitation != null) {
            Personne actuel = this.exploitation.getRepresentant();
            if (actuel != null && actuel != this && !actuel.equals(this)) {
                throw new IllegalStateException(
                        "L'exploitation " + this.exploitation.getSiret() + " a déjà un représentant (RG5)");
            }
        }
        this.estRepresentant = estRepresentant;
    }

    public Exploitation getExploitation() {
        return exploitation;
    }

    public void setExploitation(Exploitation exploitation) {
        if (exploitation == null) {
            throw new IllegalArgumentException("L'exploitation est obligatoire");
        }
        if (this.exploitation == exploitation) {
            if (!exploitation.getMembres().contains(this)) {
                exploitation.ajouterMembre(this);
            }
            return;
        }
        if (this.exploitation != null && !this.exploitation.equals(exploitation)) {
            if (this.estRepresentant) {
                throw new IllegalStateException(
                        "Impossible de retirer le représentant de l'exploitation ; désignez d'abord un autre représentant (RG5)");
            }
            Exploitation ancienne = this.exploitation;
            this.exploitation = exploitation;
            if (ancienne.getMembres().contains(this)) {
                ancienne.retirerMembre(this);
            }
        } else {
            this.exploitation = exploitation;
        }
        exploitation.ajouterMembre(this);
    }

    /** Détache la personne après son retrait d'une exploitation. */
    public void detacherExploitation() {
        if (this.exploitation == null) {
            return;
        }
        if (this.exploitation.getMembres().contains(this)) {
            this.exploitation.retirerMembre(this);
            return;
        }
        this.exploitation = null;
    }

    // ---------- Validation ----------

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
        if (!(o instanceof Personne autre)) {
            return false;
        }
        return id != null && id.equals(autre.id);
    }

    @Override
    public int hashCode() {
        return Personne.class.hashCode();
    }

    @Override
    public String toString() {
        return "Personne{id=" + id + ", nom='" + nom + "', prenom='" + prenom
                + "', estRepresentant=" + estRepresentant + "}";
    }
}
