package fr.lns.agripartage.api.securite;

import fr.lns.agripartage.api.compte.Role;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.ExploitationRepository;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.personne.PersonneRepository;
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
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Vérifie la matrice d'accès par rôle (tâche S2) de bout en bout sur les écrans web et sur l'API REST.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RoleAccesIntegrationTest {

    private static final int PORT = TestSocketUtils.findAvailableTcpPort();
    private static final String MOT_DE_PASSE = "mot-de-passe-role-2027";

    @Autowired
    private ExploitationRepository exploitations;
    @Autowired
    private PersonneRepository personnes;
    @Autowired
    private SalarieRepository salaries;
    @Autowired
    private TransactionTemplate transactions;

    private boolean initialise;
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
            Exploitation gaec = exploitations.save(new Exploitation("81234567800019", "GAEC des Chênes",
                    FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3));
            Personne adherent = personnes.save(new Personne("Peyrat", "Jean", gaec));
            Personne responsable = personnes.save(new Personne("Mazaud", "Luc", gaec));
            Personne tresoriere = personnes.save(new Personne("Marcoux", "Claire", gaec));
            salaries.save(new Salarie("S03", "Lacour", "Marc", Poste.MECANICIEN_ATELIER));
            return Map.of(
                    "adherent", adherent.getId(),
                    "responsable", responsable.getId(),
                    "tresoriere", tresoriere.getId());
        });

        Navigateur navAdmin = new Navigateur(PORT);
        String jetonAdmin = navAdmin.obtenirJeton();
        creerCompte(navAdmin, jetonAdmin, "jean.peyrat", ids.get("adherent"), null, Role.ADHERENT);
        creerCompte(navAdmin, jetonAdmin, "luc.mazaud", ids.get("responsable"), null, Role.RESPONSABLE_MATERIEL);
        creerCompte(navAdmin, jetonAdmin, "claire.marcoux", ids.get("tresoriere"), null, Role.TRESORIERE);
        creerCompte(navAdmin, jetonAdmin, "marc.lacour", null, "S03", Role.MECANICIEN);
        initialise = true;
    }

    private static void creerCompte(Navigateur navigateur, String jetonAdmin, String identifiant,
                                    Integer idPersonne, String matricule, Role role) {
        String titulaire = idPersonne != null
                ? "\"idPersonne\":" + idPersonne
                : "\"matriculeSalarie\":\"" + matricule + "\"";
        String json = "{\"motDePasse\":\"" + MOT_DE_PASSE
                + "\"," + titulaire + ",\"role\":\"" + role.name() + "\"}";
        HttpResponse<String> reponse = navigateur.posterJson("/api/comptes", json, jetonAdmin);
        assertThat(reponse.statusCode()).isEqualTo(201);
        assertThat(reponse.body()).contains("\"identifiant\":\"" + identifiant + "\"");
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
        String jetonAdherent = obtenirJeton(nav, "jean.peyrat");
        String jetonResponsable = obtenirJeton(nav, "luc.mazaud");
        String jetonTresoriere = obtenirJeton(nav, "claire.marcoux");
        String jetonMecanicien = obtenirJeton(nav, "marc.lacour");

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
        navAdherent.connecter("jean.peyrat", MOT_DE_PASSE);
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
        navMeca.connecter("marc.lacour", MOT_DE_PASSE);
        HttpResponse<String> accueilMeca = navMeca.ouvrir("/");
        assertThat(accueilMeca.statusCode()).isEqualTo(200);
        assertThat(accueilMeca.body()).doesNotContain("Factures en retard").doesNotContain("href=\"/factures\"");
        assertThat(navMeca.ouvrir("/interventions").statusCode()).isEqualTo(200);
        assertThat(navMeca.ouvrir("/pieces").statusCode()).isEqualTo(200);
        assertThat(navMeca.ouvrir("/factures").statusCode()).isEqualTo(403);
        assertThat(navMeca.ouvrir("/reservations").statusCode()).isEqualTo(403);

        // Trésorière : accès factures (dont génération) + catégories ; interdit réservations et atelier
        Navigateur navTres = new Navigateur(PORT);
        navTres.connecter("claire.marcoux", MOT_DE_PASSE);
        assertThat(navTres.ouvrir("/factures/generation").statusCode()).isEqualTo(200);
        assertThat(navTres.ouvrir("/categories").statusCode()).isEqualTo(200);
        assertThat(navTres.ouvrir("/reservations").statusCode()).isEqualTo(403);
        assertThat(navTres.ouvrir("/interventions").statusCode()).isEqualTo(403);

        // Responsable de matériel : accès matériel (dont nouveau) + réservations ; interdit génération facture
        Navigateur navResp = new Navigateur(PORT);
        navResp.connecter("luc.mazaud", MOT_DE_PASSE);
        assertThat(navResp.ouvrir("/materiels/nouveau").statusCode()).isEqualTo(200);
        assertThat(navResp.ouvrir("/reservations").statusCode()).isEqualTo(200);
        assertThat(navResp.ouvrir("/factures/generation").statusCode()).isEqualTo(403);
    }
}
