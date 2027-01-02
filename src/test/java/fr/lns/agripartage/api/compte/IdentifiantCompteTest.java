package fr.lns.agripartage.api.compte;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class IdentifiantCompteTest {

    @ParameterizedTest
    @CsvSource({
            "Jean, Peyrat, jean.peyrat",
            "Hélène, Lefèvre, helene.lefevre",
            "Jean-Pierre, Le Goff, jean-pierre.le-goff",
            "Anne, D'Arçon, anne.d-arcon",
            "Cœur, Lætitia, coeur.laetitia",
            "' Luc ', Mazaud, luc.mazaud",
            "李, Martin, martin",
            "李, 王, compte"})
    @DisplayName("identifiant prenom.nom : minuscules, sans accent, tiret pour les autres caractères")
    void generer_prenomNom(String prenom, String nom, String attendu) {
        assertThat(IdentifiantCompte.generer(prenom, nom, identifiant -> false)).isEqualTo(attendu);
    }

    @Test
    @DisplayName("homonymes : un chiffre est ajouté à la fin, le premier libre à partir de 2")
    void generer_homonymes() {
        assertThat(IdentifiantCompte.generer("Jean", "Peyrat", Set.of("jean.peyrat")::contains))
                .isEqualTo("jean.peyrat2");
        assertThat(IdentifiantCompte.generer("Jean", "Peyrat", Set.of("jean.peyrat", "jean.peyrat2")::contains))
                .isEqualTo("jean.peyrat3");
    }

    @Test
    @DisplayName("noms très longs : l'identifiant reste dans la limite de 100 caractères, chiffre compris")
    void generer_nomsLongs() {
        String premier = IdentifiantCompte.generer("a".repeat(100), "b".repeat(100), identifiant -> false);
        String second = IdentifiantCompte.generer("a".repeat(100), "b".repeat(100), premier::equals);

        assertThat(second).hasSizeLessThanOrEqualTo(100).isEqualTo(premier + "2");
    }
}
