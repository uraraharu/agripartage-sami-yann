package fr.lns.agripartage.api.materiel;

import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.CategorieService;
import fr.lns.agripartage.api.commun.Identifiants;
import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.personne.PersonneService;
import org.hibernate.Hibernate;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Cas d'utilisation du parc de matériel : création d'un automoteur ou d'un outil attelé, modification,
 * changement d'état, suppression et coût d'entretien annuel. Les règles (RG7 à RG15) sont contrôlées par
 * {@link Materiel} et ses sous-classes ; le service contrôle l'unicité du numéro et de l'immatriculation.
 */
@Service
@Transactional(readOnly = true)
public class MaterielService {

    private static final Sort TRI_PAR_NUMERO = Sort.by("numInventaire");

    private final MaterielRepository repository;
    private final CategorieService categorieService;
    private final PersonneService personneService;

    public MaterielService(MaterielRepository repository, CategorieService categorieService,
                           PersonneService personneService) {
        this.repository = repository;
        this.categorieService = categorieService;
        this.personneService = personneService;
    }

    /** Tous les matériels, ou ceux d'un état donné (par exemple les matériels en panne), par numéro. */
    public List<Materiel> lister(EtatMateriel etat) {
        return etat == null ? repository.findAll(TRI_PAR_NUMERO) : repository.findByEtat(etat, TRI_PAR_NUMERO);
    }

    /**
     * Matériel du numéro donné, sous sa classe réelle ({@link Automoteur} ou {@link OutilAttele}) même s'il avait
     * déjà été chargé comme proxy dans la transaction.
     */
    public Materiel trouver(String numInventaire) {
        Materiel materiel = repository.findById(numInventaire)
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Aucun matériel avec le numéro d'inventaire " + numInventaire));
        return (Materiel) Hibernate.unproxy(materiel);
    }

    /**
     * Crée un matériel disponible (RG12) de la famille demandée (RG9). L'état du DTO est ignoré.
     *
     * @throws IllegalArgumentException si le type, une donnée obligatoire ou une valeur est invalide
     * @throws IllegalStateException    si le numéro d'inventaire ou l'immatriculation est déjà utilisé
     */
    @Transactional
    public Materiel creer(MaterielDTO donnees) {
        if (donnees.type() == null) {
            throw new IllegalArgumentException("Le type du matériel (automoteur ou outil attelé) est obligatoire (RG9)");
        }
        Categorie categorie = chargerCategorie(donnees.idCategorie());
        Personne responsable = chargerResponsable(donnees.idResponsable());
        Materiel materiel = switch (donnees.type()) {
            case AUTOMOTEUR -> new Automoteur(donnees.numInventaire(), donnees.designation(), categorie, responsable,
                    obligatoire(donnees.puissanceCh(), "La puissance"), donnees.compteurHoraire());
            case OUTIL_ATTELE -> new OutilAttele(donnees.numInventaire(), donnees.designation(), categorie,
                    responsable, donnees.largeurTravailM(),
                    obligatoire(donnees.puissanceMinCh(), "La puissance minimale du tracteur"));
        };
        if (repository.existsById(materiel.getNumInventaire())) {
            throw new IllegalStateException(
                    "Un matériel avec le numéro d'inventaire " + materiel.getNumInventaire() + " existe déjà (RG7)");
        }
        appliquerChampsFacultatifs(materiel, donnees);
        if (materiel instanceof Automoteur automoteur) {
            appliquerImmatriculation(automoteur, donnees.immatriculation());
        }
        return repository.save(materiel);
    }

    /**
     * Modifie un matériel. Le numéro de l'URL fait foi et le type est figé (RG9, changement refusé : 409) ;
     * l'état du DTO est ignoré. Le compteur horaire d'un automoteur ne peut qu'augmenter (RG15).
     * En cas de donnée invalide, l'exception annule la transaction : rien n'est enregistré.
     */
    @Transactional
    public Materiel modifier(String numInventaire, MaterielDTO donnees) {
        Identifiants.verifierCoherence("Le numéro d'inventaire", numInventaire, donnees.numInventaire());
        Materiel materiel = trouver(numInventaire);
        if (donnees.type() != null && donnees.type() != TypeMateriel.de(materiel)) {
            throw new IllegalStateException("Le matériel " + numInventaire + " est un " + TypeMateriel.de(materiel)
                    .getLibelle() + " : son type ne peut pas être modifié (RG9)");
        }
        materiel.setDesignation(donnees.designation());
        materiel.setCategorie(chargerCategorie(donnees.idCategorie()));
        materiel.setResponsable(chargerResponsable(donnees.idResponsable()));
        appliquerChampsFacultatifs(materiel, donnees);
        if (materiel instanceof Automoteur automoteur) {
            modifierAutomoteur(automoteur, donnees);
        } else if (materiel instanceof OutilAttele outil) {
            outil.setLargeurTravailM(donnees.largeurTravailM());
            outil.setPuissanceMinCh(obligatoire(donnees.puissanceMinCh(), "La puissance minimale du tracteur"));
        }
        return materiel;
    }

    /**
     * Change l'état du matériel (RG12).
     *
     * @throws IllegalArgumentException si l'état est absent
     * @throws IllegalStateException    si le matériel est réformé (RG13, état définitif)
     */
    @Transactional
    public Materiel changerEtat(String numInventaire, EtatMateriel etat) {
        Materiel materiel = trouver(numInventaire);
        materiel.setEtat(etat);
        return materiel;
    }

    /**
     * Supprime un matériel saisi par erreur. Un matériel qui a déjà servi (réservation, intervention, bon de
     * travail) est refusé : il doit être réformé pour garder son historique (RG13).
     */
    @Transactional
    public void supprimer(String numInventaire) {
        Materiel materiel = trouver(numInventaire);
        if (!materiel.getReservations().isEmpty() || !materiel.getInterventions().isEmpty()) {
            throw new IllegalStateException("Le matériel " + numInventaire + " a des réservations ou des interventions"
                    + " : il ne peut pas être supprimé, réformez-le pour garder son historique (RG13)");
        }
        repository.delete(materiel);
        repository.flush();
    }

    /**
     * Coût d'entretien du matériel pour une année : pièces et main-d'œuvre de ses interventions.
     *
     * @throws IllegalStateException si le taux horaire d'un salarié intervenant manque pour cette année
     */
    public BigDecimal coutEntretien(String numInventaire, int annee) {
        return trouver(numInventaire).coutEntretien(annee);
    }

    // ---------- Outils ----------

    private void modifierAutomoteur(Automoteur automoteur, MaterielDTO donnees) {
        automoteur.setPuissanceCh(obligatoire(donnees.puissanceCh(), "La puissance"));
        if (donnees.compteurHoraire() != null
                && donnees.compteurHoraire().compareTo(automoteur.getCompteurHoraire()) != 0) {
            automoteur.enregistrerCompteur(donnees.compteurHoraire());
        }
        appliquerImmatriculation(automoteur, donnees.immatriculation());
    }

    private static void appliquerChampsFacultatifs(Materiel materiel, MaterielDTO donnees) {
        materiel.setMarque(donnees.marque());
        materiel.setModele(donnees.modele());
        materiel.setDateAchat(donnees.dateAchat());
        materiel.setPrixAchat(donnees.prixAchat());
    }

    /** RG10 : immatriculation facultative, unique si renseignée (comparée en majuscules). */
    private void appliquerImmatriculation(Automoteur automoteur, String immatriculation) {
        automoteur.setImmatriculation(immatriculation);
        String valeur = automoteur.getImmatriculation();
        if (valeur != null && repository.immatriculationUtiliseeParUnAutre(valeur, automoteur.getNumInventaire())) {
            throw new IllegalStateException("L'immatriculation " + valeur + " est déjà celle d'un autre automoteur (RG10)");
        }
    }

    /** Identifiant absent : null, refusé ensuite par le matériel avec son propre message (catégorie obligatoire). */
    private Categorie chargerCategorie(Integer idCategorie) {
        return idCategorie == null ? null : categorieService.trouver(idCategorie);
    }

    /** Identifiant absent : null, refusé ensuite par le matériel (RG14, responsable obligatoire). */
    private Personne chargerResponsable(Integer idResponsable) {
        return idResponsable == null ? null : personneService.trouver(idResponsable);
    }

    private static int obligatoire(Integer valeur, String libelleChamp) {
        if (valeur == null) {
            throw new IllegalArgumentException(libelleChamp + " est obligatoire");
        }
        return valeur;
    }
}
