package fr.lns.agripartage.web.compte;

import fr.lns.agripartage.api.compte.CompteDTO;
import fr.lns.agripartage.api.compte.Role;
import fr.lns.agripartage.api.personne.PersonneDTO;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.SalarieDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TitulairesTest {

    private static final PersonneDTO PEYRAT = new PersonneDTO(1, "Peyrat", "Jean", null, null, true, "81234567800019");
    private static final PersonneDTO MAZAUD = new PersonneDTO(3, "Mazaud", "Luc", null, null, true, "12345678900011");
    private static final SalarieDTO BROUSSE =
            new SalarieDTO("S02", "Brousse", "Thomas", Poste.CHAUFFEUR_MECANICIEN, null, true);
    private static final SalarieDTO LACOUR =
            new SalarieDTO("S03", "Lacour", "Marc", Poste.MECANICIEN_ATELIER, null, false);

    private static final CompteDTO ADMIN = new CompteDTO(1, "admin", null, null, null, Role.ADMINISTRATEUR);
    private static final CompteDTO COMPTE_PEYRAT = new CompteDTO(2, "jean", null, 1, null, Role.ADHERENT);
    private static final CompteDTO COMPTE_BROUSSE = new CompteDTO(3, "thomas", null, null, "S02", Role.MECANICIEN);

    private final Titulaires titulaires = new Titulaires(List.of(PEYRAT, MAZAUD), List.of(BROUSSE, LACOUR));

    @Test
    @DisplayName("nom du titulaire : personne, salarié, ou aucun pour l'administration")
    void nomDe() {
        assertThat(titulaires.nomDe(COMPTE_PEYRAT)).isEqualTo("Jean Peyrat (adhérent)");
        assertThat(titulaires.nomDe(COMPTE_BROUSSE)).isEqualTo("Thomas Brousse (salarié S02)");
        assertThat(titulaires.nomDe(ADMIN)).isEqualTo("Aucun (administration)");
    }

    @Test
    @DisplayName("titulaire absent des listes : son identifiant est affiché")
    void nomDe_inconnu() {
        Titulaires vides = new Titulaires(List.of(), List.of());

        assertThat(vides.nomDe(COMPTE_PEYRAT)).isEqualTo("Personne n° 1");
        assertThat(vides.nomDe(COMPTE_BROUSSE)).isEqualTo("Salarié S02");
    }

    @Test
    @DisplayName("seuls les titulaires sans compte sont proposés")
    void sansCompte() {
        List<CompteDTO> comptes = List.of(ADMIN, COMPTE_PEYRAT, COMPTE_BROUSSE);

        assertThat(titulaires.personnesSansCompte(comptes))
                .containsExactly(new Titulaires.Choix("personne:3", "Luc Mazaud"));
        assertThat(titulaires.salariesSansCompte(comptes))
                .containsExactly(new Titulaires.Choix("salarie:S03", "Marc Lacour (S03)"));
    }
}
