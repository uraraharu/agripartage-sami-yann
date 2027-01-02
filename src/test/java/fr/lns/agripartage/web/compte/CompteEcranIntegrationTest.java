package fr.lns.agripartage.web.compte;

import fr.lns.agripartage.api.compte.CompteRepository;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import fr.lns.agripartage.api.salarie.SalarieRepository;
import fr.lns.agripartage.web.commun.Navigateur;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.TestSocketUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/** Parcours réel : l'administrateur crée un compte à l'écran, son titulaire se connecte sans accéder aux comptes. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
class CompteEcranIntegrationTest {

    private static final int PORT = TestSocketUtils.findAvailableTcpPort();
    private static final String MOT_DE_PASSE = "tracteur-bleu-42";

    @Autowired
    private SalarieRepository salaries;
    @Autowired
    private CompteRepository comptes;

    @DynamicPropertySource
    static void adresse(DynamicPropertyRegistry proprietes) {
        proprietes.add("spring.datasource.url", () -> "jdbc:h2:mem:compteecranintegrationtest;DB_CLOSE_DELAY=-1");
        proprietes.add("server.port", () -> PORT);
        proprietes.add("agripartage.api.url", () -> "http://localhost:" + PORT);
    }

    @Test
    @DisplayName("compte créé par l'administrateur : connexion possible, écran Comptes interdit aux autres rôles")
    void parcoursComplet() {
        salaries.save(new Salarie("S42", "Martin", "Paul", Poste.CHAUFFEUR_MECANICIEN));
        Navigateur admin = new Navigateur(PORT);
        admin.connecter(Navigateur.ADMIN, Navigateur.MOT_DE_PASSE_ADMIN);
        assertThat(admin.ouvrir("/").body()).contains("href=\"/comptes\"");

        assertThat(admin.posterFormulaire("/comptes/nouveau", "/comptes",
                "titulaire=salarie:S42&role=TRESORIERE&motDePasse=" + MOT_DE_PASSE).body())
                .as("rôle incompatible forcé hors du formulaire").contains("pas possible pour un salarié");

        HttpResponse<String> creation = admin.posterFormulaire("/comptes/nouveau", "/comptes",
                "identifiant=pirate&titulaire=salarie:S42&role=MECANICIEN&motDePasse=" + MOT_DE_PASSE);

        assertThat(creation.statusCode()).isEqualTo(302);
        assertThat(admin.ouvrir("/comptes").body())
                .contains("Identifiant de connexion : paul.martin", "Paul Martin (salarié S42)")
                .doesNotContain(MOT_DE_PASSE, "pirate");

        salaries.save(new Salarie("S43", "Martin", "Paul", Poste.MECANICIEN_ATELIER));
        admin.posterFormulaire("/comptes/nouveau", "/comptes",
                "titulaire=salarie:S43&role=MECANICIEN&motDePasse=" + MOT_DE_PASSE);
        assertThat(admin.ouvrir("/comptes").body()).as("homonyme").contains("paul.martin2");

        Navigateur paul = new Navigateur(PORT);
        assertThat(paul.connecter("paul.martin", MOT_DE_PASSE).headers().firstValue("Location").orElseThrow())
                .doesNotContain("erreur");
        HttpResponse<String> accueil = paul.ouvrir("/");
        assertThat(accueil.statusCode()).isEqualTo(200);
        assertThat(accueil.body()).doesNotContain("href=\"/comptes\"");
        assertThat(paul.ouvrir("/comptes").statusCode()).isEqualTo(403);
        assertThat(paul.ouvrir("/comptes/nouveau").statusCode()).isEqualTo(403);
        assertThat(paul.posterFormulaire("/", "/comptes", "identifiant=pirate").statusCode()).isEqualTo(403);
    }

    @Test
    @DisplayName("bannière jusqu'au changement du mot de passe provisoire, et de nouveau après une réinitialisation")
    void banniereEtReinitialisation() {
        String banniere = "Votre mot de passe est provisoire";
        salaries.save(new Salarie("S50", "Morel", "Lise", Poste.MECANICIEN_ATELIER));
        Navigateur admin = new Navigateur(PORT);
        admin.connecter(Navigateur.ADMIN, Navigateur.MOT_DE_PASSE_ADMIN);
        assertThat(admin.ouvrir("/").body()).doesNotContain(banniere);
        admin.posterFormulaire("/comptes/nouveau", "/comptes",
                "titulaire=salarie:S50&role=MECANICIEN&motDePasse=" + MOT_DE_PASSE);
        Integer id = comptes.findByIdentifiant("lise.morel").orElseThrow().getId();
        String reinitialisation = "/comptes/" + id + "/mot-de-passe";

        Navigateur lise = new Navigateur(PORT);
        lise.connecter("lise.morel", MOT_DE_PASSE);
        assertThat(lise.ouvrir("/").body()).contains(banniere);
        assertThat(lise.ouvrir("/materiels").body()).contains(banniere);
        assertThat(lise.ouvrir(reinitialisation).statusCode()).isEqualTo(403);
        assertThat(lise.posterFormulaire("/", reinitialisation, "motDePasse=" + MOT_DE_PASSE).statusCode())
                .isEqualTo(403);

        lise.posterFormulaire("/mon-compte/mot-de-passe", "/mon-compte/mot-de-passe", "motDePasseActuel="
                + MOT_DE_PASSE + "&nouveauMotDePasse=choisi-par-lise&confirmationMotDePasse=choisi-par-lise");
        assertThat(lise.ouvrir("/").body()).as("même session").doesNotContain(banniere);

        assertThat(admin.posterFormulaire(reinitialisation, reinitialisation, "motDePasse=provisoire-2027")
                .statusCode()).isEqualTo(302);
        Navigateur retour = new Navigateur(PORT);
        assertThat(retour.connecter("lise.morel", "choisi-par-lise").headers().firstValue("Location").orElseThrow())
                .endsWith("?erreur");
        retour.connecter("lise.morel", "provisoire-2027");
        assertThat(retour.ouvrir("/").body()).contains(banniere);
    }

    @Test
    @DisplayName("API : réinitialisation réservée à l'administrateur, refusée pour son propre compte")
    void reinitialisation_api() throws Exception {
        salaries.save(new Salarie("S51", "Roux", "Alex", Poste.MECANICIEN_ATELIER));
        Navigateur navigateur = new Navigateur(PORT);
        String admin = navigateur.obtenirJeton();
        navigateur.posterJson("/api/comptes",
                "{\"motDePasse\":\"" + MOT_DE_PASSE + "\",\"matriculeSalarie\":\"S51\"}", admin);
        String alex = navigateur.posterJson("/api/connexion",
                "{\"identifiant\":\"alex.roux\",\"motDePasse\":\"" + MOT_DE_PASSE + "\"}", null).body()
                .replaceFirst(".*\"jeton\":\"([^\"]+)\".*", "$1");
        Integer idAdmin = comptes.findByIdentifiant(Navigateur.ADMIN).orElseThrow().getId();
        Integer idAlex = comptes.findByIdentifiant("alex.roux").orElseThrow().getId();

        assertThat(reinitialiser(idAlex, null)).isEqualTo(401);
        assertThat(reinitialiser(idAlex, alex)).isEqualTo(403);
        assertThat(reinitialiser(idAdmin, alex)).isEqualTo(403);
        assertThat(reinitialiser(idAdmin, admin)).isEqualTo(409);
        assertThat(reinitialiser(idAlex, admin)).isEqualTo(204);
    }

    private static int reinitialiser(Integer id, String jeton) throws Exception {
        HttpRequest.Builder requete = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + PORT + "/api/comptes/" + id + "/mot-de-passe"))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString("{\"nouveauMotDePasse\":\"provisoire-2027\"}"));
        if (jeton != null) {
            requete.header("Authorization", "Bearer " + jeton);
        }
        return HttpClient.newHttpClient().send(requete.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    @Test
    @DisplayName("sans connexion : renvoi vers la page de connexion")
    void anonyme() {
        HttpResponse<String> reponse = new Navigateur(PORT).ouvrir("/comptes");

        assertThat(reponse.statusCode()).isEqualTo(302);
        assertThat(reponse.headers().firstValue("Location").orElseThrow()).endsWith("/connexion");
    }
}
