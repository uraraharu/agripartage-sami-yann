package fr.lns.agripartage.facture;

import fr.lns.agripartage.bontravail.BonTravailService;
import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.exploitation.ExploitationService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Cas d'utilisation des factures : création avec ses bons, paiement et suppression d'une facture non payée.
 * Les règles (RG45 à RG52) sont contrôlées par {@link Facture} ; le service vérifie l'unicité (numéro, et
 * exploitation + mois).
 * <p>
 * Les factures renvoyées ont leurs bons, tarifs, taux et franchises chargés dans la transaction, pour que les
 * totaux puissent être calculés ensuite par le controller.
 */
@Service
@Transactional(readOnly = true)
public class FactureService {

    private final FactureRepository repository;
    private final ExploitationService exploitationService;
    private final BonTravailService bonTravailService;

    public FactureService(FactureRepository repository,
                          ExploitationService exploitationService,
                          BonTravailService bonTravailService) {
        this.repository = repository;
        this.exploitationService = exploitationService;
        this.bonTravailService = bonTravailService;
    }

    public List<Facture> lister() {
        return preparer(repository.findAll(Sort.by("numFacture")));
    }

    public List<Facture> listerParExploitation(String siret) {
        Exploitation exploitation = chargerExploitation(siret);
        return preparer(repository.findByExploitationSiretOrderByMoisFactureAsc(exploitation.getSiret()));
    }

    public Facture trouver(String numFacture) {
        return preparer(chargerFacture(numFacture));
    }

    /**
     * Crée une facture avec les bons indiqués. Taux de TVA, statut, paiement et totaux du DTO sont ignorés ;
     * sans date d'émission, la date du jour est utilisée.
     *
     * @throws IllegalStateException si le numéro existe déjà ou si l'exploitation a déjà une facture pour ce mois
     *                               (RG45), ou si un bon est déjà facturé (RG46)
     */
    @Transactional
    public Facture creer(FactureDTO donnees) {
        Exploitation exploitation = chargerExploitation(donnees.siretExploitation());
        LocalDate dateEmission = donnees.dateEmission() != null ? donnees.dateEmission() : LocalDate.now();
        Facture facture = new Facture(donnees.numFacture(), exploitation, donnees.moisFacture(), dateEmission);
        if (repository.existsById(facture.getNumFacture())) {
            throw new IllegalStateException("Une facture avec le numéro " + facture.getNumFacture() + " existe déjà");
        }
        if (repository.existsByExploitationSiretAndMoisFacture(exploitation.getSiret(), facture.getMoisFacture())) {
            throw new IllegalStateException("L'exploitation " + exploitation.getSiret()
                    + " a déjà une facture pour le mois " + facture.getMoisFacture() + " (RG45)");
        }
        // L'identifiant étant attribué, save() fait un merge et renvoie une copie gérée : les bons (déjà gérés)
        // doivent pointer vers cette copie, sinon Hibernate refuse la référence à une facture non enregistrée.
        // Une exception sur un bon annule la transaction : la facture n'est pas enregistrée.
        Facture enregistree = repository.save(facture);
        numerosDeBons(donnees).forEach(numBon -> enregistree.ajouterBon(bonTravailService.trouver(numBon)));
        return preparer(enregistree);
    }

    /** RG52 : enregistre le paiement d'une facture. */
    @Transactional
    public Facture enregistrerPaiement(String numFacture, LocalDate datePaiement) {
        Facture facture = chargerFacture(numFacture);
        facture.enregistrerPaiement(datePaiement);
        return preparer(facture);
    }

    /** Supprime une facture non payée ; ses bons redeviennent facturables. */
    @Transactional
    public void supprimer(String numFacture) {
        Facture facture = chargerFacture(numFacture);
        facture.libererBons();
        repository.delete(facture);
    }

    // ---------- Outils ----------

    private Facture chargerFacture(String numFacture) {
        return repository.findAvecDetailsByNumFacture(numFacture)
                .orElseThrow(() -> new RessourceIntrouvableException("Aucune facture avec le numéro " + numFacture));
    }

    private Exploitation chargerExploitation(String siret) {
        if (siret == null || siret.isBlank()) {
            throw new IllegalArgumentException("Le SIRET de l'exploitation facturée est obligatoire (RG45)");
        }
        return exploitationService.trouver(siret.strip());
    }

    /** Numéros de bons du DTO, sans vide ni doublon ; liste absente = facture sans bon. */
    private static List<String> numerosDeBons(FactureDTO donnees) {
        if (donnees.numBons() == null) {
            return List.of();
        }
        return donnees.numBons().stream()
                .filter(Objects::nonNull)
                .map(String::strip)
                .filter(numero -> !numero.isEmpty())
                .distinct()
                .toList();
    }

    /** Charge, dans la transaction, tout ce que demandent les totaux (bons, tarifs, taux, franchises). */
    private static Facture preparer(Facture facture) {
        facture.totalTTC();
        return facture;
    }

    private static List<Facture> preparer(List<Facture> factures) {
        factures.forEach(FactureService::preparer);
        return factures;
    }
}
