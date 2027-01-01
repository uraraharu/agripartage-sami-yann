package fr.lns.agripartage.web.connexion;

import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import fr.lns.agripartage.api.salarie.SalarieRepository;
import fr.lns.agripartage.api.securite.JetonService;
import fr.lns.agripartage.web.commun.Navigateur;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.test.util.TestSocketUtils;

import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;

/** Parcours complet dans un vrai serveur : la page de connexion appelle réellement l'API, filtres compris. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
class ConnexionIntegrationTest {

    private static final int PORT = TestSocketUtils.findAvailableTcpPort();

    private final Navigateur navigateur = new Navigateur(PORT);

    @Autowired
    private SalarieRepository salaries;

    @MockitoSpyBean
    private JwtDecoder decodeur;

    @DynamicPropertySource
    static void adresse(DynamicPropertyRegistry proprietes) {
        proprietes.add("spring.datasource.url", () -> "jdbc:h2:mem:connexionintegrationtest;DB_CLOSE_DELAY=-1");
        proprietes.add("server.port", () -> PORT);
        proprietes.add("agripartage.api.url", () -> "http://localhost:" + PORT);
    }

    private static void verifierRedirection(HttpResponse<String> reponse, String fin) {
        assertThat(reponse.statusCode()).isEqualTo(302);
        assertThat(reponse.headers().firstValue("Location")).hasValueSatisfying(
                adresse -> assertThat(adresse).endsWith(fin));
    }

    @Test
    @DisplayName("sans connexion : les écrans et Swagger renvoient à la page de connexion, la feuille de style est servie")
    void anonyme_ecrans() {
        verifierRedirection(navigateur.ouvrir("/"), "/connexion");
        verifierRedirection(navigateur.ouvrir("/salaries"), "/connexion");
        verifierRedirection(navigateur.ouvrir("/v3/api-docs"), "/connexion");
        assertThat(navigateur.ouvrir("/css/agripartage.css").statusCode()).isEqualTo(200);
        assertThat(navigateur.ouvrir("/connexion").body()).contains("Mot de passe").doesNotContain("Se déconnecter");
    }

    @Test
    @DisplayName("vérification de santé : ouverte sans connexion, sans détail ; le reste d'Actuator est fermé")
    void anonyme_sante() {
        HttpResponse<String> sante = navigateur.appelerApi("/actuator/health", null);

        assertThat(sante.statusCode()).isEqualTo(200);
        assertThat(sante.body()).contains("\"status\":\"UP\"").doesNotContain("components", "db", "H2");
        assertThat(sante.headers().firstValue("Set-Cookie")).as("aucune session créée").isEmpty();
        verifierRedirection(navigateur.ouvrir("/actuator"), "/connexion");
        verifierRedirection(navigateur.ouvrir("/actuator/env"), "/connexion");
    }

    @Test
    @DisplayName("sans jeton ou avec un faux jeton : l'API répond 401 en JSON")
    void anonyme_api() {
        HttpResponse<String> sansJeton = navigateur.appelerApi("/api/salaries", null);

        assertThat(sansJeton.statusCode()).isEqualTo(401);
        assertThat(sansJeton.body()).contains("\"statut\":401", "Connexion requise");
        assertThat(navigateur.appelerApi("/api/salaries", "a.b.c").statusCode()).isEqualTo(401);
        assertThat(navigateur.posterJson("/api/salaries", "{}", null).statusCode()).isEqualTo(401);
    }

    @Test
    @DisplayName("connexion, écran demandé affiché avec les données de l'API, puis déconnexion")
    void parcoursComplet() {
        verifierRedirection(navigateur.ouvrir("/salaries"), "/connexion");
        HttpResponse<String> connexion = navigateur.connecter(Navigateur.ADMIN, Navigateur.MOT_DE_PASSE_ADMIN);
        assertThat(connexion.statusCode()).isEqualTo(302);
        assertThat(connexion.headers().firstValue("Location").orElseThrow()).contains("/salaries");

        HttpResponse<String> ecran = navigateur.ouvrir("/salaries");
        assertThat(ecran.statusCode()).isEqualTo(200);
        assertThat(ecran.body()).contains("Se déconnecter").contains(">admin<");

        assertThat(navigateur.appelerApi("/api/salaries", null).statusCode())
                .as("la session du navigateur ne donne pas accès à l'API").isEqualTo(401);

        verifierRedirection(navigateur.posterFormulaire("/", "/deconnexion", ""), "/connexion?deconnecte");
        verifierRedirection(navigateur.ouvrir("/salaries"), "/connexion");
        assertThat(navigateur.ouvrir("/connexion?deconnecte").body()).contains("Vous êtes déconnecté.");
    }

    @Test
    @DisplayName("mauvais mot de passe : retour à la connexion avec un message")
    void motDePasseFaux() {
        verifierRedirection(navigateur.connecter(Navigateur.ADMIN, "faux-mot-de-passe"), "/connexion?erreur");
        assertThat(navigateur.ouvrir("/connexion?erreur").body()).contains("Identifiant ou mot de passe incorrect.");
        verifierRedirection(navigateur.ouvrir("/"), "/connexion");
    }

    @Test
    @DisplayName("formulaire sans jeton CSRF : refusé")
    void sansCsrf_refuse() {
        navigateur.connecter(Navigateur.ADMIN, Navigateur.MOT_DE_PASSE_ADMIN);

        assertThat(navigateur.posterSansCsrf("/salaries", "matricule=S77").statusCode()).isEqualTo(403);
    }

    @Test
    @DisplayName("jeton refusé par l'API en cours de session : session fermée, puis reconnexion possible")
    void jetonExpire_retourConnexion() {
        navigateur.connecter(Navigateur.ADMIN, Navigateur.MOT_DE_PASSE_ADMIN);
        doThrow(new BadJwtException("expiré")).when(decodeur).decode(anyString());

        verifierRedirection(navigateur.ouvrir("/salaries"), "/connexion?expiree");
        verifierRedirection(navigateur.ouvrir("/"), "/connexion");
        assertThat(navigateur.ouvrir("/connexion?expiree").body()).contains("Votre session a expiré");
    }

    @Test
    @DisplayName("compte d'un salarié créé par l'API : mot de passe jamais renvoyé, identité dans le jeton")
    void compteDeSalarie() {
        salaries.save(new Salarie("S42", "Martin", "Paul", Poste.CHAUFFEUR_MECANICIEN));
        String admin = navigateur.obtenirJeton();
        String compte = "{\"identifiant\":\"Paul.Martin\",\"motDePasse\":\"tracteur-bleu-42\",\"matriculeSalarie\":\"S42\"}";

        HttpResponse<String> creation = navigateur.posterJson("/api/comptes", compte, admin);

        assertThat(creation.statusCode()).isEqualTo(201);
        assertThat(creation.body()).contains("paul.martin", "S42").doesNotContain("motDePasse", "tracteur", "$2a$");
        assertThat(navigateur.posterJson("/api/comptes", compte, admin).statusCode()).isEqualTo(409);
        String adresse = creation.headers().firstValue("Location").orElseThrow();
        assertThat(navigateur.appelerApi(adresse, admin).body()).contains("S42");
        assertThat(navigateur.appelerApi("/api/comptes", admin).body()).contains("admin", "S42").doesNotContain("$2a$");

        String connexion = navigateur.posterJson("/api/connexion",
                "{\"identifiant\":\"paul.martin\",\"motDePasse\":\"tracteur-bleu-42\"}", null).body();
        Jwt jeton = decodeur.decode(connexion.replaceFirst(".*\"jeton\":\"([^\"]+)\".*", "$1"));
        assertThat(jeton.getSubject()).isEqualTo("paul.martin");
        assertThat(jeton.getClaimAsString(JetonService.MATRICULE_SALARIE)).isEqualTo("S42");
    }
}
