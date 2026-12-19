package fr.lns.agripartage.web.facture;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Optional;

/**
 * Saisie du formulaire « Générer la facture du mois ». Objet de formulaire lié par Spring MVC (d'où les
 * setters) ; il ne contrôle que la présence des champs. Les règles (mois terminé, mois déjà facturé, bons
 * à facturer…) sont vérifiées par l'API, dont le message est affiché tel quel.
 */
public class GenerationFactureFormulaire {

    static final String MESSAGE_EXPLOITATION_ABSENTE = "Choisissez l'exploitation à facturer";
    static final String MESSAGE_MOIS_ABSENT = "Indiquez le mois à facturer";

    private String siret;

    @DateTimeFormat(pattern = "yyyy-MM")
    private YearMonth mois;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateEmission;

    /** Premier champ obligatoire manquant, s'il y en a un. */
    public Optional<String> champObligatoireManquant() {
        if (siret == null || siret.isBlank()) {
            return Optional.of(MESSAGE_EXPLOITATION_ABSENTE);
        }
        if (mois == null) {
            return Optional.of(MESSAGE_MOIS_ABSENT);
        }
        return Optional.empty();
    }

    public String getSiret() {
        return siret;
    }

    public void setSiret(String siret) {
        this.siret = siret;
    }

    public YearMonth getMois() {
        return mois;
    }

    public void setMois(YearMonth mois) {
        this.mois = mois;
    }

    public LocalDate getDateEmission() {
        return dateEmission;
    }

    public void setDateEmission(LocalDate dateEmission) {
        this.dateEmission = dateEmission;
    }
}
