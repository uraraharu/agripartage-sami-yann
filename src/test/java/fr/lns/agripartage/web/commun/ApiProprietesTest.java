package fr.lns.agripartage.web.commun;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApiProprietesTest {

    @Test
    @DisplayName("Une URL http absolue est acceptée, sans les espaces autour")
    void constructeur_urlValide_conservee() {
        assertThat(new ApiProprietes("  http://localhost:8080 ").url()).isEqualTo("http://localhost:8080");
        assertThat(new ApiProprietes("https://api.agripartage.fr").url()).isEqualTo("https://api.agripartage.fr");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("Une URL absente est refusée")
    void constructeur_urlAbsente_refusee(String url) {
        assertThatThrownBy(() -> new ApiProprietes(url))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("La propriété agripartage.api.url (URL de l'API) doit être renseignée");
    }

    @ParameterizedTest
    @ValueSource(strings = {"localhost:8080", "/api", "ftp://serveur", "http://", "http://exemple .fr"})
    @DisplayName("Une URL relative, sans hôte, mal formée ou d'un autre protocole est refusée")
    void constructeur_urlInvalide_refusee(String url) {
        assertThatThrownBy(() -> new ApiProprietes(url))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageStartingWith("La propriété agripartage.api.url doit être une URL http ou https absolue");
    }
}
