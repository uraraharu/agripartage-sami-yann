package fr.lns.agripartage.web.commun;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ErreurApiExceptionTest {

    @Test
    @DisplayName("Une erreur 4xx est une erreur client, une 5xx non")
    void estErreurClient_selonStatut() {
        ErreurApiException conflit = new ErreurApiException(409, "Conflit");
        ErreurApiException serveur = new ErreurApiException(500, "Panne");

        assertThat(conflit.getStatut()).isEqualTo(409);
        assertThat(conflit.getMessage()).isEqualTo("Conflit");
        assertThat(conflit.estErreurClient()).isTrue();
        assertThat(serveur.estErreurClient()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(ints = {200, 399, 600})
    @DisplayName("Un statut hors 400-599 est refusé")
    void constructeur_statutHorsErreur_refuse(int statut) {
        assertThatThrownBy(() -> new ErreurApiException(statut, "Message"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Le statut d'une erreur de l'API doit être compris entre 400 et 599 : " + statut);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    @DisplayName("Un message absent est refusé")
    void constructeur_messageAbsent_refuse(String message) {
        assertThatThrownBy(() -> new ErreurApiException(400, message))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Le message d'une erreur de l'API doit être renseigné");
    }
}
