package fr.lns.agripartage.api.facture;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.time.YearMonth;

/** Stocke un mois ({@link YearMonth}) dans une colonne {@code CHAR(7)} au format AAAA-MM (ex. 2026-08). */
@Converter
public class ConvertisseurMois implements AttributeConverter<YearMonth, String> {

    @Override
    public String convertToDatabaseColumn(YearMonth mois) {
        return mois == null ? null : mois.toString();
    }

    @Override
    public YearMonth convertToEntityAttribute(String valeur) {
        return valeur == null ? null : YearMonth.parse(valeur);
    }
}
