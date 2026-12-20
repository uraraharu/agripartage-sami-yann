package fr.lns.agripartage.api.materiel;

import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.CategorieService;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.ExploitationService;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.intervention.Intervention;
import fr.lns.agripartage.api.intervention.TypeIntervention;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.personne.PersonneService;
import fr.lns.agripartage.api.reservation.Reservation;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Service du parc de matériel, sur la base H2 de test avec les vrais services de catégorie et de personne. */
@DataJpaTest
@Import({MaterielService.class, CategorieService.class, PersonneService.class, ExploitationService.class})
class MaterielServiceTest {

    @Autowired
    private MaterielService service;

    @Autowired
    private TestEntityManager entityManager;

    private Categorie moissonneuses;
    private Categorie charrues;
    private Personne peyrat;
    private Personne martin;

    @BeforeEach
    void setUp() {
        Exploitation gaec = entityManager.persist(new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2010, 1, 15), 10));
        moissonneuses = entityManager.persist(new Categorie("Moissonneuse-batteuse", UniteFacturation.HECTARE));
        charrues = entityManager.persist(new Categorie("Charrue", UniteFacturation.HECTARE));
        peyrat = entityManager.persist(new Personne("Peyrat", "Jean", gaec));
        martin = entityManager.persist(new Personne("Martin", "Paul", gaec));
        entityManager.flush();
    }

    private MaterielDTO automoteur(String numInventaire, String immatriculation) {
        return new MaterielDTO(numInventaire, TypeMateriel.AUTOMOTEUR, "Moissonneuse 300 ch", "Claas", "Lexion",
                LocalDate.of(2020, 6, 1), new BigDecimal("250000.00"), null, moissonneuses.getId(), peyrat.getId(),
                300, new BigDecimal("2323.0"), immatriculation, null, null);
    }

    private MaterielDTO outil(String numInventaire) {
        return new MaterielDTO(numInventaire, TypeMateriel.OUTIL_ATTELE, "Charrue 5 corps", null, null, null, null,
                null, charrues.getId(), peyrat.getId(), null, null, null, new BigDecimal("2.10"), 120);
    }

    private MaterielDTO avecCompteur(MaterielDTO dto, String compteur) {
        return new MaterielDTO(dto.numInventaire(), dto.type(), dto.designation(), dto.marque(), dto.modele(),
                dto.dateAchat(), dto.prixAchat(), dto.etat(), dto.idCategorie(), dto.idResponsable(),
                dto.puissanceCh(), new BigDecimal(compteur), dto.immatriculation(), null, null);
    }

    @Nested
    @DisplayName("Création (RG7 à RG12)")
    class Creation {

        @Test
        @DisplayName("un automoteur est créé disponible, avec son immatriculation en majuscules")
        void creer_automoteur() {
            Materiel cree = service.creer(automoteur("MOI-01", "ab-123-cd"));

            assertThat(cree).isInstanceOf(Automoteur.class);
            assertThat(cree.getEtat()).isEqualTo(EtatMateriel.DISPONIBLE);
            assertThat(((Automoteur) cree).getImmatriculation()).isEqualTo("AB-123-CD");
            assertThat(cree.getMarque()).isEqualTo("Claas");
        }

        @Test
        @DisplayName("un outil attelé est créé avec sa largeur et sa puissance minimale (RG11)")
        void creer_outil() {
            Materiel cree = service.creer(outil("CHA-01"));

            assertThat(cree).isInstanceOf(OutilAttele.class);
            assertThat(((OutilAttele) cree).getLargeurTravailM()).isEqualByComparingTo("2.10");
            assertThat(MaterielDTO.depuis(cree).puissanceCh()).isNull();
        }

        @Test
        @DisplayName("l'état demandé est ignoré : un nouveau matériel est disponible (RG12)")
        void creer_etatIgnore() {
            MaterielDTO dto = automoteur("MOI-01", null);
            MaterielDTO enPanne = new MaterielDTO(dto.numInventaire(), dto.type(), dto.designation(), null, null,
                    null, null, EtatMateriel.EN_PANNE, dto.idCategorie(), dto.idResponsable(), 300,
                    new BigDecimal("10.0"), null, null, null);

            assertThat(service.creer(enPanne).getEtat()).isEqualTo(EtatMateriel.DISPONIBLE);
        }

        @Test
        @DisplayName("un type absent est refusé (RG9)")
        void creer_sansType_refuse() {
            MaterielDTO dto = outil("CHA-01");
            MaterielDTO sansType = new MaterielDTO("CHA-01", null, dto.designation(), null, null, null, null, null,
                    dto.idCategorie(), dto.idResponsable(), null, null, null, dto.largeurTravailM(), 120);

            assertThatThrownBy(() -> service.creer(sansType))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le type du matériel (automoteur ou outil attelé) est obligatoire (RG9)");
        }

        @Test
        @DisplayName("une puissance absente est refusée avec un message clair")
        void creer_puissanceAbsente_refusee() {
            MaterielDTO dto = automoteur("MOI-01", null);
            MaterielDTO sansPuissance = new MaterielDTO("MOI-01", TypeMateriel.AUTOMOTEUR, dto.designation(), null,
                    null, null, null, null, dto.idCategorie(), dto.idResponsable(), null, new BigDecimal("1.0"),
                    null, null, null);

            assertThatThrownBy(() -> service.creer(sansPuissance))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La puissance est obligatoire");
        }

        @Test
        @DisplayName("un numéro d'inventaire déjà utilisé est refusé (RG7)")
        void creer_numeroExistant_refuse() {
            service.creer(outil("CHA-01"));
            entityManager.flush();

            assertThatThrownBy(() -> service.creer(outil("CHA-01")))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Un matériel avec le numéro d'inventaire CHA-01 existe déjà (RG7)");
        }

        @Test
        @DisplayName("une immatriculation déjà utilisée par un autre automoteur est refusée (RG10)")
        void creer_immatriculationEnDouble_refusee() {
            service.creer(automoteur("MOI-01", "AB-123-CD"));
            entityManager.flush();

            assertThatThrownBy(() -> service.creer(automoteur("MOI-02", "ab-123-cd")))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("L'immatriculation AB-123-CD est déjà celle d'un autre automoteur (RG10)");
        }

        @Test
        @DisplayName("une catégorie inconnue est signalée comme introuvable, une catégorie absente est refusée")
        void creer_categorieInconnueOuAbsente() {
            MaterielDTO dto = outil("CHA-01");
            MaterielDTO inconnue = new MaterielDTO("CHA-01", TypeMateriel.OUTIL_ATTELE, dto.designation(), null,
                    null, null, null, null, 999, dto.idResponsable(), null, null, null, dto.largeurTravailM(), 120);
            MaterielDTO absente = new MaterielDTO("CHA-01", TypeMateriel.OUTIL_ATTELE, dto.designation(), null,
                    null, null, null, null, null, dto.idResponsable(), null, null, null, dto.largeurTravailM(), 120);

            assertThatThrownBy(() -> service.creer(inconnue)).isInstanceOf(RessourceIntrouvableException.class);
            assertThatThrownBy(() -> service.creer(absente))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La catégorie du matériel est obligatoire");
        }
    }

    @Nested
    @DisplayName("Lecture")
    class Lecture {

        @Test
        @DisplayName("lister trie par numéro et filtre par état ; trouver un numéro inconnu lève une exception")
        void lister_et_trouver() {
            service.creer(outil("CHA-01"));
            service.creer(automoteur("MOI-01", null));
            service.changerEtat("MOI-01", EtatMateriel.EN_PANNE);
            entityManager.flush();
            entityManager.clear();

            assertThat(service.lister(null)).extracting(Materiel::getNumInventaire).containsExactly("CHA-01", "MOI-01");
            assertThat(service.lister(EtatMateriel.EN_PANNE)).extracting(Materiel::getNumInventaire)
                    .containsExactly("MOI-01");
            assertThat(service.trouver("MOI-01")).isInstanceOf(Automoteur.class);
            assertThatThrownBy(() -> service.trouver("XXX-99"))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Aucun matériel avec le numéro d'inventaire XXX-99");
        }

        @Test
        @DisplayName("trouver renvoie la classe réelle même si le matériel a d'abord été chargé comme proxy")
        void trouver_apresProxy_classeReelle() {
            service.creer(automoteur("MOI-01", null));
            entityManager.flush();
            entityManager.clear();
            entityManager.getEntityManager().getReference(Materiel.class, "MOI-01");

            assertThat(service.trouver("MOI-01")).isInstanceOf(Automoteur.class);
        }
    }

    @Nested
    @DisplayName("Modification")
    class Modification {

        @Test
        @DisplayName("modifier change désignation, catégorie, responsable et compteur (qui augmente)")
        void modifier_valide() {
            service.creer(automoteur("MOI-01", "AB-123-CD"));
            MaterielDTO dto = automoteur("MOI-01", "AB-123-CD");
            MaterielDTO modifie = new MaterielDTO("MOI-01", null, "Moissonneuse révisée", null, null, null, null,
                    null, charrues.getId(), martin.getId(), 320, new BigDecimal("2400.5"), null, null, null);

            Materiel materiel = service.modifier(dto.numInventaire(), modifie);

            assertThat(materiel.getDesignation()).isEqualTo("Moissonneuse révisée");
            assertThat(materiel.getCategorie()).isEqualTo(charrues);
            assertThat(materiel.estResponsable(martin)).isTrue();
            assertThat(((Automoteur) materiel).getCompteurHoraire()).isEqualByComparingTo("2400.5");
            assertThat(((Automoteur) materiel).getImmatriculation()).isNull();
            assertThat(materiel.getMarque()).isNull();
        }

        @Test
        @DisplayName("une immatriculation déjà celle d'un autre automoteur est refusée avec un message clair (RG10)")
        void modifier_immatriculationEnDouble_refusee() {
            service.creer(automoteur("MOI-01", "AB-123-CD"));
            service.creer(automoteur("MOI-02", null));
            entityManager.flush();

            assertThatThrownBy(() -> service.modifier("MOI-02", automoteur("MOI-02", "ab-123-cd")))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("L'immatriculation AB-123-CD est déjà celle d'un autre automoteur (RG10)");
        }

        @Test
        @DisplayName("un automoteur peut garder sa propre immatriculation en modification")
        void modifier_memeImmatriculation_acceptee() {
            service.creer(automoteur("MOI-01", "AB-123-CD"));
            entityManager.flush();

            Materiel materiel = service.modifier("MOI-01", automoteur("MOI-01", "AB-123-CD"));
            entityManager.flush();

            assertThat(((Automoteur) materiel).getImmatriculation()).isEqualTo("AB-123-CD");
        }

        @Test
        @DisplayName("un compteur inférieur au compteur actuel est refusé (RG15)")
        void modifier_compteurEnBaisse_refuse() {
            service.creer(automoteur("MOI-01", null));

            assertThatThrownBy(() -> service.modifier("MOI-01", avecCompteur(automoteur("MOI-01", null), "2000.0")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Le compteur horaire ne peut qu'augmenter");
        }

        @Test
        @DisplayName("un compteur égal au compteur actuel est accepté sans nouveau relevé")
        void modifier_compteurInchange_accepte() {
            service.creer(automoteur("MOI-01", null));

            Materiel materiel = service.modifier("MOI-01", automoteur("MOI-01", null));

            assertThat(((Automoteur) materiel).getCompteurHoraire()).isEqualByComparingTo("2323.0");
        }

        @Test
        @DisplayName("le type ne peut pas changer (RG9) et le numéro du corps doit être celui de l'URL")
        void modifier_typeOuNumeroIncoherent_refuse() {
            service.creer(outil("CHA-01"));
            MaterielDTO dto = outil("CHA-01");
            MaterielDTO autreType = new MaterielDTO("CHA-01", TypeMateriel.AUTOMOTEUR, dto.designation(), null,
                    null, null, null, null, dto.idCategorie(), dto.idResponsable(), 100, BigDecimal.ONE, null,
                    null, null);

            assertThatThrownBy(() -> service.modifier("CHA-01", autreType))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Le matériel CHA-01 est un outil attelé : son type ne peut pas être modifié (RG9)");
            assertThatThrownBy(() -> service.modifier("CHA-02", dto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le numéro d'inventaire du corps (CHA-01) ne correspond pas à celui de l'URL (CHA-02)");
        }

        @Test
        @DisplayName("un outil attelé modifie sa largeur et sa puissance minimale")
        void modifier_outil() {
            service.creer(outil("CHA-01"));
            MaterielDTO dto = outil("CHA-01");
            MaterielDTO modifie = new MaterielDTO("CHA-01", TypeMateriel.OUTIL_ATTELE, dto.designation(), null,
                    null, null, null, null, dto.idCategorie(), dto.idResponsable(), null, null, null,
                    new BigDecimal("3.00"), 150);

            OutilAttele outil = (OutilAttele) service.modifier("CHA-01", modifie);

            assertThat(outil.getLargeurTravailM()).isEqualByComparingTo("3.00");
            assertThat(outil.getPuissanceMinCh()).isEqualTo(150);
        }
    }

    @Nested
    @DisplayName("État, suppression et coût d'entretien")
    class EtatEtCout {

        @Test
        @DisplayName("changerEtat passe en panne puis en réforme ; la réforme est définitive (RG13)")
        void changerEtat_reformeDefinitive() {
            service.creer(outil("CHA-01"));

            assertThat(service.changerEtat("CHA-01", EtatMateriel.EN_PANNE).getEtat()).isEqualTo(EtatMateriel.EN_PANNE);
            service.changerEtat("CHA-01", EtatMateriel.REFORME);
            assertThatThrownBy(() -> service.changerEtat("CHA-01", EtatMateriel.DISPONIBLE))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Le matériel CHA-01 est réformé : son état ne peut plus changer (RG13)");
        }

        @Test
        @DisplayName("supprimer retire un matériel jamais utilisé")
        void supprimer_jamaisUtilise() {
            service.creer(outil("CHA-01"));
            entityManager.flush();

            service.supprimer("CHA-01");

            assertThat(service.lister(null)).isEmpty();
        }

        @Test
        @DisplayName("supprimer refuse un matériel qui a une réservation : il faut le réformer (RG13)")
        void supprimer_avecReservation_refuse() {
            Materiel charrue = service.creer(outil("CHA-01"));
            entityManager.persist(new Reservation("R-0001", charrue, peyrat, LocalDateTime.of(2026, 8, 1, 9, 0),
                    LocalDateTime.of(2026, 8, 13, 7, 0), LocalDateTime.of(2026, 8, 14, 20, 0)));
            entityManager.flush();

            assertThatThrownBy(() -> service.supprimer("CHA-01"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Le matériel CHA-01 a des réservations ou des interventions : il ne peut pas être"
                            + " supprimé, réformez-le pour garder son historique (RG13)");
        }

        @Test
        @DisplayName("coutEntretien additionne la main-d'œuvre des interventions de l'année demandée seulement")
        void coutEntretien_parAnnee() {
            Materiel charrue = service.creer(outil("CHA-01"));
            Salarie mecanicien = new Salarie("S02", "Durand", "Luc", Poste.MECANICIEN_ATELIER);
            mecanicien.ajouterTauxHoraire(2026, new BigDecimal("30.00"));
            entityManager.persist(mecanicien);
            entityManager.persist(new Intervention("A-2026-001", charrue, mecanicien, LocalDate.of(2026, 3, 2),
                    TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("2.5")));
            entityManager.flush();
            entityManager.clear();

            assertThat(service.coutEntretien("CHA-01", 2026)).isEqualByComparingTo("75.00");
            assertThat(service.coutEntretien("CHA-01", 2025)).isEqualByComparingTo("0.00");
        }
    }
}
