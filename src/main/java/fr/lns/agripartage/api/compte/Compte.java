package fr.lns.agripartage.api.compte;

import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.salarie.Salarie;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Compte de connexion. Son titulaire est une personne d'une exploitation <b>ou</b> un salarié, jamais les deux.
 * Seul le compte d'administration créé au premier démarrage n'a pas de titulaire ({@link #administration}).
 * <p>
 * Le compte ne reçoit que l'empreinte du mot de passe : le mot de passe en clair est haché par {@link CompteService}.
 */
@Entity
@Table(name = "compte")
public class Compte {

    private static final int LONGUEUR_MAX_IDENTIFIANT = 100;
    private static final int LONGUEUR_EMPREINTE = 60;
    private static final Pattern FORMAT_IDENTIFIANT = Pattern.compile("[a-z0-9][a-z0-9._@+-]{2,99}");
    private static final Pattern FORMAT_EMPREINTE = Pattern.compile("\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_compte", nullable = false, updatable = false)
    private Integer id;

    @Column(name = "identifiant", length = LONGUEUR_MAX_IDENTIFIANT, nullable = false, unique = true, updatable = false)
    private String identifiant;

    @Column(name = "empreinte_mot_de_passe", length = LONGUEUR_EMPREINTE, nullable = false)
    private String empreinteMotDePasse;

    /** Vrai si le mot de passe a été choisi par l'administrateur : le titulaire doit le changer. */
    @Column(name = "mot_de_passe_provisoire", nullable = false)
    private boolean motDePasseProvisoire;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", length = 30, nullable = false)
    private Role role;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_personne", unique = true, updatable = false)
    private Personne personne;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "matricule", unique = true, updatable = false)
    private Salarie salarie;

    /** Constructeur réservé à JPA. */
    protected Compte() {
    }

    public Compte(String identifiant, String empreinteMotDePasse, Personne personne) {
        this(identifiant, empreinteMotDePasse, personne, Role.ADHERENT);
    }

    public Compte(String identifiant, String empreinteMotDePasse, Personne personne, Role role) {
        this(identifiant, empreinteMotDePasse, role);
        if (personne == null) {
            throw new IllegalArgumentException("La personne titulaire du compte est obligatoire");
        }
        verifierRole(role, Role.pourPersonne(), "un adhérent");
        this.personne = personne;
        this.motDePasseProvisoire = true;
    }

    public Compte(String identifiant, String empreinteMotDePasse, Salarie salarie) {
        this(identifiant, empreinteMotDePasse, salarie, Role.MECANICIEN);
    }

    public Compte(String identifiant, String empreinteMotDePasse, Salarie salarie, Role role) {
        this(identifiant, empreinteMotDePasse, role);
        if (salarie == null) {
            throw new IllegalArgumentException("Le salarié titulaire du compte est obligatoire");
        }
        verifierRole(role, Role.pourSalarie(), "un salarié");
        this.salarie = salarie;
        this.motDePasseProvisoire = true;
    }

    private Compte(String identifiant, String empreinteMotDePasse, Role role) {
        if (role == null) {
            throw new IllegalArgumentException("Le rôle du compte est obligatoire");
        }
        this.identifiant = validerIdentifiant(identifiant);
        this.empreinteMotDePasse = validerEmpreinte(empreinteMotDePasse);
        this.role = role;
    }

    /** Compte d'administration, sans titulaire : il sert à créer les premiers comptes. */
    public static Compte administration(String identifiant, String empreinteMotDePasse) {
        return new Compte(identifiant, empreinteMotDePasse, Role.ADMINISTRATEUR);
    }

    /** Forme enregistrée d'un identifiant : sans espaces autour, en minuscules. */
    public static String normaliser(String identifiant) {
        return identifiant == null ? "" : identifiant.strip().toLowerCase(Locale.ROOT);
    }

    /** Mot de passe choisi par le titulaire : remplace l'empreinte après contrôle du format BCrypt (S4). */
    public void changerMotDePasse(String nouvelleEmpreinte) {
        this.empreinteMotDePasse = validerEmpreinte(nouvelleEmpreinte);
        this.motDePasseProvisoire = false;
    }

    /** Mot de passe choisi par l'administrateur (oubli) : provisoire jusqu'à ce que le titulaire le change. */
    public void reinitialiserMotDePasse(String nouvelleEmpreinte) {
        this.empreinteMotDePasse = validerEmpreinte(nouvelleEmpreinte);
        this.motDePasseProvisoire = true;
    }

    // ---------- Accesseurs ----------

    public Integer getId() {
        return id;
    }

    public String getIdentifiant() {
        return identifiant;
    }

    public String getEmpreinteMotDePasse() {
        return empreinteMotDePasse;
    }

    public boolean isMotDePasseProvisoire() {
        return motDePasseProvisoire;
    }

    public Role getRole() {
        return role;
    }

    /** Personne titulaire, ou null si le compte est celui d'un salarié ou de l'administration. */
    public Personne getPersonne() {
        return personne;
    }

    /** Salarié titulaire, ou null si le compte est celui d'une personne ou de l'administration. */
    public Salarie getSalarie() {
        return salarie;
    }

    // ---------- Contrôles ----------

    private static void verifierRole(Role role, List<Role> possibles, String titulaire) {
        if (!possibles.contains(role)) {
            throw new IllegalArgumentException(
                    "Le rôle « " + role.getLibelle() + " » n'est pas possible pour " + titulaire);
        }
    }

    private static String validerIdentifiant(String identifiant) {
        String valeur = normaliser(identifiant);
        if (valeur.isEmpty()) {
            throw new IllegalArgumentException("L'identifiant du compte est obligatoire");
        }
        if (!FORMAT_IDENTIFIANT.matcher(valeur).matches()) {
            throw new IllegalArgumentException("L'identifiant du compte doit compter de 3 à " + LONGUEUR_MAX_IDENTIFIANT
                    + " caractères : lettres sans accent, chiffres et . _ @ + -");
        }
        return valeur;
    }

    /** Refuse tout ce qui n'est pas une empreinte BCrypt, donc un mot de passe en clair passé par erreur. */
    private static String validerEmpreinte(String empreinte) {
        if (empreinte == null || !FORMAT_EMPREINTE.matcher(empreinte).matches()) {
            throw new IllegalArgumentException("Le mot de passe du compte doit être haché (BCrypt)");
        }
        return empreinte;
    }

    // ---------- Identité ----------

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Compte autre)) {
            return false;
        }
        return identifiant != null && identifiant.equals(autre.getIdentifiant());
    }

    @Override
    public int hashCode() {
        return Compte.class.hashCode();
    }

    @Override
    public String toString() {
        return "Compte{id=" + id + ", identifiant='" + identifiant + "'}";
    }
}
