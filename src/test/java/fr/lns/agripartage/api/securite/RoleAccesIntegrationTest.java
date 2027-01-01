package fr.lns.agripartage.api.securite;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.bontravail.BonTravailRepository;
import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.CategorieRepository;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.compte.Role;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.ExploitationRepository;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.facture.Facture;
import fr.lns.agripartage.api.facture.FactureRepository;
import fr.lns.agripartage.api.materiel.Automoteur;
import fr.lns.agripartage.api.materiel.MaterielRepository;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.personne.PersonneRepository;
import fr.lns.agripartage.api.reservation.Reservation;
import fr.lns.agripartage.api.reservation.ReservationRepository;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import fr.lns.agripartage.api.salarie.SalarieRepository;
import fr.lns.agripartage.web.commun.Navigateur;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.TestSocketUtils;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Vérifie la matrice d'accès par rôle (tâche S2) et les règles d'accès métier (tâche S3)
 * de bout en bout sur les écrans web et sur l'API REST.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RoleAccesIntegrationTest {

    private static final int PORT = TestSocketUtils.findAvailableTcpPort();
    private static final String MOT_DE_PASSE = "mot-de-passe-role-2027";
    private static final String SIRET_GAEC = "81234567800019";
    private static final String SIRET_EARL = "91234567800027";

    @Autowired
    private ExploitationRepository exploitations;
    @Autowired
    private PersonneRepository personnes;
    @Autowired
    private SalarieRepository salaries;
    @Autowired
    private CategorieRepository categories;
    @Autowired
    private MaterielRepository materiels;
    @Autowired
    private ReservationRepository reservations;
    @Autowired
    private BonTravailRepository bons;
    @Autowired
    private FactureRepository factures;
    @Autowired
    private TransactionTemplate transactions;

    private boolean initialise;
    private int idLuc;
    private int idSophie;
    private final HttpClient http = HttpClient.newHttpClient();

    @DynamicPropertySource
    static void adresse(DynamicPropertyRegistry proprietes) {
        proprietes.add("spring.datasource.url", () -> "jdbc:h2:mem:roleaccesintegrationtest;DB_CLOSE_DELAY=-1");
        proprietes.add("server.port", () -> PORT);
        proprietes.add("agripartage.api.url", () -> "http://localhost:" + PORT);
    }

    @BeforeAll
    void preparerComptes() {
        if (initialise) {
            return;
        }
        Map<String, Integer> ids = transactions.execute(statut -> {
            Exploitation gaec = exploitations.save(new Exploitation(SIRET_GAEC, "GAEC des Chênes",
                    FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3));
            Exploitation earl = exploitations.save(new Exploitation(SIRET_EARL, "EARL du Moulin",
                    FormeJuridique.EARL, LocalDate.of(2021, 5, 10), 2));

            Personne adherent = personnes.save(new Personne("Peyrat", "Jean", gaec));
            Personne representantGaec = personnes.save(new Personne("Guibert", "Paul", gaec));
            gaec.designerRepresentant(representantGaec);
            Personne responsable = personnes.save(new Personne("Mazaud", "Luc", gaec));
            Personne tresoriere = personnes.save(new Personne("Marcoux", "Claire", gaec));
            Personne respEarl = personnes.save(new Personne("Dupont", "Alain", earl));
            earl.designerRepresentant(respEarl);
            Personne adherentEarl = personnes.save(new Personne("Leroy", "Sophie", earl));
            salaries.save(new Salarie("S03", "Lacour", "Marc", Poste.MECANICIEN_ATELIER));

            Categorie catMoiss = new Categorie("Moissonneuse", UniteFacturation.HECTARE);
            catMoiss.ajouterTarif(2026, new BigDecimal("138.00"));
            categories.save(catMoiss);
            Categorie catTract = new Categorie("Tracteur", UniteFacturation.HEURE);
            catTract.ajouterTarif(2026, new BigDecimal("46.00"));
            categories.save(catTract);

            Automoteur moissonneuse = materiels.save(new Automoteur("MOI-02", "Moissonneuse",
                    catMoiss, responsable, 300, new BigDecimal("2000.0")));
            Automoteur tracteur = materiels.save(new Automoteur("TRA-02", "Tracteur",
                    catTract, respEarl, 180, new BigDecimal("1500.0")));

            LocalDateTime demande = LocalDateTime.of(2026, 8, 1, 9, 0);
            reservations.save(new Reservation("R-0501", moissonneuse, adherent, demande,
                    LocalDateTime.of(2026, 8, 10, 8, 0), LocalDateTime.of(2026, 8, 10, 18, 0)));
            reservations.save(new Reservation("R-0502", moissonneuse, adherentEarl, demande,
                    LocalDateTime.of(2026, 8, 12, 8, 0), LocalDateTime.of(2026, 8, 12, 18, 0)));
            reservations.save(new Reservation("R-0503", tracteur, adherentEarl, demande,
                    LocalDateTime.of(2026, 8, 14, 8, 0), LocalDateTime.of(2026, 8, 14, 18, 0)));

            BonTravail bonGaec = bons.save(new BonTravail("0501", moissonneuse, adherent, LocalDate.of(2026, 8, 10),
                    new BigDecimal("10.0"), new BigDecimal("2000.0"), new BigDecimal("2005.0")));
            BonTravail bonEarl = bons.save(new BonTravail("0502", tracteur, adherentEarl, LocalDate.of(2026, 8, 14),
                    new BigDecimal("5.0"), new BigDecimal("1500.0"), new BigDecimal("1505.0")));

            Facture factureGaec = factures.save(
                    new Facture("2026-0501", gaec, YearMonth.of(2026, 8), LocalDate.of(2026, 9, 5)));
            factureGaec.ajouterBon(bonGaec);
            Facture factureEarl = factures.save(
                    new Facture("2026-0502", earl, YearMonth.of(2026, 8), LocalDate.of(2026, 9, 5)));
            factureEarl.ajouterBon(bonEarl);

            return Map.of(
                    "adherent", adherent.getId(),
                    "representantGaec", representantGaec.getId(),
                    "responsable", responsable.getId(),
                    "tresoriere", tresoriere.getId(),
                    "respEarl", respEarl.getId(),
                    "adherentEarl", adherentEarl.getId());
        });

        idLuc = ids.get("responsable");
        idSophie = ids.get("adherentEarl");
        Navigateur navAdmin = new Navigateur(PORT);
        String jetonAdmin = navAdmin.obtenirJeton();
        creerCompte(navAdmin, jetonAdmin, "adherent.jean", ids.get("adherent"), null, Role.ADHERENT);
        creerCompte(navAdmin, jetonAdmin, "rep.paul", ids.get("representantGaec"), null, Role.ADHERENT);
        creerCompte(navAdmin, jetonAdmin, "resp.luc", ids.get("responsable"), null, Role.RESPONSABLE_MATERIEL);
        creerCompte(navAdmin, jetonAdmin, "tres.claire", ids.get("tresoriere"), null, Role.TRESORIERE);
        creerCompte(navAdmin, jetonAdmin, "earl.alain", ids.get("respEarl"), null, Role.RESPONSABLE_MATERIEL);
        creerCompte(navAdmin, jetonAdmin, "meca.marc", null, "S03", Role.MECANICIEN);
        initialise = true;
    }

    private static void creerCompte(Navigateur navigateur, String jetonAdmin, String identifiant,
                                    Integer idPersonne, String matricule, Role role) {
        String titulaire = idPersonne != null
                ? "\"idPersonne\":" + idPersonne
                : "\"matriculeSalarie\":\"" + matricule + "\"";
        String json = "{\"identifiant\":\"" + identifiant + "\",\"motDePasse\":\"" + MOT_DE_PASSE
                + "\"," + titulaire + ",\"role\":\"" + role.name() + "\"}";
        HttpResponse<String> reponse = navigateur.posterJson("/api/comptes", json, jetonAdmin);
        assertThat(reponse.statusCode()).isEqualTo(201);
    }

    private static String obtenirJeton(Navigateur navigateur, String identifiant) {
        String json = "{\"identifiant\":\"" + identifiant + "\",\"motDePasse\":\"" + MOT_DE_PASSE + "\"}";
        HttpResponse<String> reponse = navigateur.posterJson("/api/connexion", json, null);
        assertThat(reponse.statusCode()).isEqualTo(200);
        return reponse.body().replaceFirst(".*\"jeton\":\"([^\"]+)\".*", "$1");
    }

    private int putApi(String chemin, String jeton) throws IOException, InterruptedException {
        HttpRequest requete = HttpRequest.newBuilder(URI.create("http://localhost:" + PORT + chemin))
                .header("Authorization", "Bearer " + jeton)
                .PUT(HttpRequest.BodyPublishers.noBody())
                .build();
        return http.send(requete, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    @Test
    @DisplayName("API : chaque rôle est restreint à son périmètre (403 Forbidden hors périmètre)")
    void api_accesSelonRole() throws Exception {
        Navigateur nav = new Navigateur(PORT);
        String jetonAdmin = nav.obtenirJeton();
        String jetonAdherent = obtenirJeton(nav, "adherent.jean");
        String jetonResponsable = obtenirJeton(nav, "resp.luc");
        String jetonTresoriere = obtenirJeton(nav, "tres.claire");
        String jetonMecanicien = obtenirJeton(nav, "meca.marc");

        // /api/comptes réservé à l'administrateur
        assertThat(nav.appelerApi("/api/comptes", jetonAdmin).statusCode()).isEqualTo(200);
        assertThat(nav.appelerApi("/api/comptes", jetonAdherent).statusCode()).isEqualTo(403);
        assertThat(nav.appelerApi("/api/comptes", jetonTresoriere).statusCode()).isEqualTo(403);
        assertThat(nav.appelerApi("/api/comptes", jetonMecanicien).statusCode()).isEqualTo(403);

        // Factures : lecture autorisée hors mécanicien ; génération/paiement réservée trésorière + admin
        assertThat(nav.appelerApi("/api/factures", jetonMecanicien).statusCode()).isEqualTo(403);
        assertThat(nav.appelerApi("/api/factures", jetonAdherent).statusCode()).isEqualTo(200);
        assertThat(nav.posterJson("/api/factures", "{}", jetonAdherent).statusCode()).isEqualTo(403);
        assertThat(nav.posterJson("/api/factures", "{}", jetonResponsable).statusCode()).isEqualTo(403);
        assertThat(nav.posterJson("/api/factures", "{}", jetonTresoriere).statusCode()).isNotIn(401, 403);

        // Atelier (pièces et interventions) : écriture réservée mécanicien + admin
        assertThat(nav.appelerApi("/api/pieces", jetonAdherent).statusCode()).isEqualTo(403);
        assertThat(nav.appelerApi("/api/pieces", jetonMecanicien).statusCode()).isEqualTo(200);
        assertThat(nav.posterJson("/api/interventions", "{}", jetonAdherent).statusCode()).isEqualTo(403);
        assertThat(nav.posterJson("/api/interventions", "{}", jetonTresoriere).statusCode()).isEqualTo(403);
        assertThat(nav.posterJson("/api/interventions", "{}", jetonMecanicien).statusCode()).isNotIn(401, 403);

        // Matériel : écriture réservée responsable matériel + admin ; état aussi mécanicien
        assertThat(nav.posterJson("/api/materiels", "{}", jetonAdherent).statusCode()).isEqualTo(403);
        assertThat(nav.posterJson("/api/materiels", "{}", jetonMecanicien).statusCode()).isEqualTo(403);
        assertThat(nav.posterJson("/api/materiels", "{}", jetonResponsable).statusCode()).isNotIn(401, 403);
        assertThat(putApi("/api/materiels/MOI-01/etat?etat=EN_REVISION", jetonAdherent)).isEqualTo(403);
        assertThat(putApi("/api/materiels/MOI-01/etat?etat=EN_REVISION", jetonMecanicien)).isNotIn(401, 403);

        // Réservations : réservées adhérent, responsable, admin ; confirmation réservée responsable + admin
        assertThat(nav.appelerApi("/api/reservations", jetonMecanicien).statusCode()).isEqualTo(403);
        assertThat(nav.posterJson("/api/reservations", "{}", jetonAdherent).statusCode()).isNotIn(401, 403);
        assertThat(nav.posterJson("/api/reservations", "{}", jetonTresoriere).statusCode()).isEqualTo(403);
        assertThat(putApi("/api/reservations/R-0001/confirmer?idConfirmateur=1", jetonAdherent)).isEqualTo(403);
        assertThat(putApi("/api/reservations/R-0001/confirmer?idConfirmateur=1", jetonResponsable)).isNotIn(401, 403);

        // Exploitations : création réservée administrateur
        assertThat(nav.posterJson("/api/exploitations", "{}", jetonTresoriere).statusCode()).isEqualTo(403);
        assertThat(nav.posterJson("/api/exploitations", "{}", jetonAdmin).statusCode()).isNotIn(401, 403);
    }

    @Test
    @DisplayName("Écrans web : navigation et routes protégées selon le rôle connecté")
    void web_accesSelonRole() {
        // Adhérent : accès accueil + réservations + factures en lecture ; interdit atelier, salariés, génération facture
        Navigateur navAdherent = new Navigateur(PORT);
        navAdherent.connecter("adherent.jean", MOT_DE_PASSE);
        assertThat(navAdherent.ouvrir("/").statusCode()).isEqualTo(200);
        assertThat(navAdherent.ouvrir("/reservations").statusCode()).isEqualTo(200);
        assertThat(navAdherent.ouvrir("/factures").statusCode()).isEqualTo(200);
        assertThat(navAdherent.ouvrir("/interventions").statusCode()).isEqualTo(403);
        assertThat(navAdherent.ouvrir("/pieces").statusCode()).isEqualTo(403);
        assertThat(navAdherent.ouvrir("/salaries").statusCode()).isEqualTo(403);
        assertThat(navAdherent.ouvrir("/factures/generation").statusCode()).isEqualTo(403);
        assertThat(navAdherent.ouvrir("/materiels/nouveau").statusCode()).isEqualTo(403);
        assertThat(navAdherent.posterFormulaire("/reservations", "/reservations/R-0001/confirmer", "")
                .statusCode()).isEqualTo(403);

        // Mécanicien : accès accueil (sans 403) + atelier + pièces ; interdit factures et réservations
        Navigateur navMeca = new Navigateur(PORT);
        navMeca.connecter("meca.marc", MOT_DE_PASSE);
        HttpResponse<String> accueilMeca = navMeca.ouvrir("/");
        assertThat(accueilMeca.statusCode()).isEqualTo(200);
        assertThat(accueilMeca.body()).doesNotContain("Factures en retard").doesNotContain("href=\"/factures\"");
        assertThat(navMeca.ouvrir("/interventions").statusCode()).isEqualTo(200);
        assertThat(navMeca.ouvrir("/pieces").statusCode()).isEqualTo(200);
        assertThat(navMeca.ouvrir("/factures").statusCode()).isEqualTo(403);
        assertThat(navMeca.ouvrir("/reservations").statusCode()).isEqualTo(403);

        // Trésorière : accès factures (dont génération) + catégories ; interdit réservations et atelier
        Navigateur navTres = new Navigateur(PORT);
        navTres.connecter("tres.claire", MOT_DE_PASSE);
        assertThat(navTres.ouvrir("/factures/generation").statusCode()).isEqualTo(200);
        assertThat(navTres.ouvrir("/categories").statusCode()).isEqualTo(200);
        assertThat(navTres.ouvrir("/reservations").statusCode()).isEqualTo(403);
        assertThat(navTres.ouvrir("/interventions").statusCode()).isEqualTo(403);

        // Responsable de matériel : accès matériel (dont nouveau) + réservations ; interdit génération facture
        Navigateur navResp = new Navigateur(PORT);
        navResp.connecter("resp.luc", MOT_DE_PASSE);
        assertThat(navResp.ouvrir("/materiels/nouveau").statusCode()).isEqualTo(200);
        assertThat(navResp.ouvrir("/reservations").statusCode()).isEqualTo(200);
        assertThat(navResp.ouvrir("/factures/generation").statusCode()).isEqualTo(403);
    }

    @Test
    @DisplayName("S3 : isolation par exploitation, RG6 (factures au représentant) et RG24 (confirmation responsable)")
    void apiEtWeb_reglesAccesMetierS3() throws Exception {
        Navigateur nav = new Navigateur(PORT);
        String jetonJean = obtenirJeton(nav, "adherent.jean");
        String jetonPaulRep = obtenirJeton(nav, "rep.paul");
        String jetonLucResp = obtenirJeton(nav, "resp.luc");
        String jetonAlainEarl = obtenirJeton(nav, "earl.alain");
        String jetonTresoriere = obtenirJeton(nav, "tres.claire");

        // 1. Isolation par exploitation (exploitations, réservations, bons de travail)
        assertThat(nav.appelerApi("/api/exploitations", jetonJean).body())
                .contains(SIRET_GAEC)
                .doesNotContain(SIRET_EARL);
        assertThat(nav.appelerApi("/api/exploitations/" + SIRET_EARL, jetonJean).statusCode()).isEqualTo(403);

        assertThat(nav.appelerApi("/api/reservations", jetonJean).body())
                .contains("R-0501")
                .doesNotContain("R-0503");
        assertThat(nav.appelerApi("/api/reservations/R-0503", jetonJean).statusCode()).isEqualTo(403);
        assertThat(nav.posterJson("/api/reservations",
                "{\"numReservation\":\"R-0599\",\"numInventaireMateriel\":\"TRA-02\",\"idDemandeur\":" + idSophie
                        + ",\"debut\":\"2026-08-20T08:00\",\"fin\":\"2026-08-20T18:00\"}",
                jetonJean).statusCode()).isEqualTo(403);

        assertThat(nav.appelerApi("/api/bons-travail", jetonJean).body())
                .contains("0501")
                .doesNotContain("0502");
        assertThat(nav.appelerApi("/api/bons-travail/0502", jetonJean).statusCode()).isEqualTo(403);
        assertThat(nav.posterJson("/api/bons-travail",
                "{\"numBon\":\"0599\",\"numInventaireMateriel\":\"TRA-02\",\"idRedacteur\":" + idSophie
                        + ",\"dateBon\":\"2026-08-20\",\"quantiteRealisee\":2}",
                jetonJean).statusCode()).isEqualTo(403);

        // 2. RG6 : factures accessibles uniquement au représentant (ou trésorière / admin)
        HttpResponse<String> facturesJean = nav.appelerApi("/api/factures", jetonJean);
        assertThat(facturesJean.statusCode()).isEqualTo(200);
        assertThat(facturesJean.body()).isEqualTo("[]");
        assertThat(nav.appelerApi("/api/factures/2026-0501", jetonJean).statusCode()).isEqualTo(403);
        assertThat(nav.appelerApi("/api/factures?siret=" + SIRET_GAEC, jetonJean).statusCode()).isEqualTo(403);

        HttpResponse<String> facturesPaul = nav.appelerApi("/api/factures", jetonPaulRep);
        assertThat(facturesPaul.statusCode()).isEqualTo(200);
        assertThat(facturesPaul.body()).contains("2026-0501").doesNotContain("2026-0502");
        assertThat(nav.appelerApi("/api/factures/2026-0501", jetonPaulRep).statusCode()).isEqualTo(200);
        assertThat(nav.appelerApi("/api/factures/2026-0502", jetonPaulRep).statusCode()).isEqualTo(403);

        assertThat(nav.appelerApi("/api/factures", jetonTresoriere).body())
                .contains("2026-0501")
                .contains("2026-0502");

        // 3. RG24 : confirmation autorisée uniquement pour le responsable du matériel concerné
        assertThat(nav.appelerApi("/api/reservations", jetonLucResp).body()).contains("R-0502");
        assertThat(putApi("/api/reservations/R-0502/confirmer", jetonAlainEarl)).isEqualTo(403);
        assertThat(putApi("/api/reservations/R-0502/confirmer?idConfirmateur=" + idLuc, jetonAlainEarl)).isEqualTo(403);
        assertThat(putApi("/api/reservations/R-0502/confirmer", jetonLucResp)).isEqualTo(200);

        // 4. Écrans web : formulaire de confirmation masqué à l'adhérent et visibilité RG6 des factures
        Navigateur navJean = new Navigateur(PORT);
        navJean.connecter("adherent.jean", MOT_DE_PASSE);
        assertThat(navJean.ouvrir("/reservations/R-0501").body()).doesNotContain("Confirmer la réservation");
        assertThat(navJean.ouvrir("/factures").body()).doesNotContain("2026-0501");

        Navigateur navPaul = new Navigateur(PORT);
        navPaul.connecter("rep.paul", MOT_DE_PASSE);
        assertThat(navPaul.ouvrir("/factures").body())
                .contains("2026-0501")
                .doesNotContain("2026-0502");

        Navigateur navLuc = new Navigateur(PORT);
        navLuc.connecter("resp.luc", MOT_DE_PASSE);
        assertThat(navLuc.ouvrir("/reservations/R-0501").body()).contains("Confirmer la réservation");
    }
}
