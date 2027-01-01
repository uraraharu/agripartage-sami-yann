package fr.lns.agripartage.api.facture;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.bontravail.BonTravailService;
import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.ExploitationService;
import fr.lns.agripartage.api.securite.ControleAccesMetier;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;

/**
 * Cas d'utilisation des factures : génération de la facture mensuelle, création avec des bons choisis, paiement
 * et suppression d'une facture non payée.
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
    private final ControleAccesMetier controleAcces;

    public FactureService(FactureRepository repository,
                          ExploitationService exploitationService,
                          BonTravailService bonTravailService) {
        this(repository, exploitationService, bonTravailService, (ControleAccesMetier) null);
    }

    @Autowired
    FactureService(FactureRepository repository,
                   ExploitationService exploitationService,
                   BonTravailService bonTravailService,
                   ObjectProvider<ControleAccesMetier> accesProvider) {
        this(repository, exploitationService, bonTravailService,
                accesProvider != null ? accesProvider.getIfAvailable() : null);
    }

    private FactureService(FactureRepository repository,
                           ExploitationService exploitationService,
                           BonTravailService bonTravailService,
                           ControleAccesMetier controleAcces) {
        this.repository = repository;
        this.exploitationService = exploitationService;
        this.bonTravailService = bonTravailService;
        this.controleAcces = controleAcces;
    }

    public List<Facture> lister() {
        List<Facture> factures = repository.findAll(Sort.by("numFacture"));
        if (controleAcces != null) {
            factures = factures.stream()
                    .filter(controleAcces::peutVoirFacture)
                    .toList();
        }
        return preparer(factures);
    }

    public List<Facture> listerParExploitation(String siret) {
        Exploitation exploitation = chargerExploitation(siret);
        if (controleAcces != null) {
            controleAcces.verifierAccesFactureExploitation(exploitation.getSiret());
        }
        return preparer(repository.findByExploitationSiretOrderByMoisFactureAsc(exploitation.getSiret()));
    }

    public Facture trouver(String numFacture) {
        Facture facture = chargerFacture(numFacture);
        if (controleAcces != null) {
            controleAcces.verifierAccesFactureExploitation(facture.getExploitation().getSiret());
        }
        return preparer(facture);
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
        List<BonTravail> bons = numerosDeBons(donnees).stream().map(bonTravailService::trouver).toList();
        return enregistrer(facture, bons);
    }

    /**
     * Génère la facture mensuelle d'une exploitation (RG45) : tous ses bons non facturés du mois, avec les
     * franchises de casse qui s'y rattachent (RG47), sous le numéro suivant de l'année d'émission (RG48 : 0001
     * pour la première facture de l'année).
     *
     * @param dateEmission date d'émission ; la date du jour si elle est absente
     * @throws IllegalArgumentException si le SIRET ou le mois est absent, ou si le mois n'est pas terminé
     * @throws IllegalStateException    si l'exploitation a déjà une facture pour ce mois (RG45) ou n'a aucun bon
     *                                  à facturer
     */
    @Transactional
    public Facture genererFactureMensuelle(String siret, YearMonth mois, LocalDate dateEmission) {
        Exploitation exploitation = chargerExploitation(siret);
        if (mois == null) {
            throw new IllegalArgumentException("Le mois à facturer est obligatoire (RG45)");
        }
        verifierMoisNonFacture(exploitation.getSiret(), mois);
        LocalDate emission = dateEmission != null ? dateEmission : LocalDate.now();
        List<BonTravail> bons = bonTravailService.listerAFacturer(exploitation.getSiret(), mois);
        if (bons.isEmpty()) {
            throw new IllegalStateException("Aucun bon à facturer pour l'exploitation " + exploitation.getSiret()
                    + " en " + mois);
        }
        Facture facture = new Facture(numeroSuivant(emission.getYear()), exploitation, mois, emission);
        return enregistrer(facture, bons);
    }

    /** RG48 : numéro suivant de l'année, à partir du plus grand numéro déjà attribué cette année. */
    private String numeroSuivant(int annee) {
        String dernier = repository.findTopByNumFactureStartingWithOrderByNumFactureDesc(annee + "-")
                .map(Facture::getNumFacture)
                .orElse(null);
        return Facture.numeroSuivant(annee, dernier);
    }

    /**
     * Contrôle l'unicité (numéro, exploitation + mois), enregistre la facture puis lui ajoute ses bons.
     * L'identifiant étant attribué, save() fait un merge et renvoie une copie gérée : les bons (déjà gérés)
     * doivent pointer vers cette copie, sinon Hibernate refuse la référence à une facture non enregistrée.
     * Une exception sur un bon annule la transaction : la facture n'est pas enregistrée.
     */
    private Facture enregistrer(Facture facture, List<BonTravail> bons) {
        if (repository.existsById(facture.getNumFacture())) {
            throw new IllegalStateException("Une facture avec le numéro " + facture.getNumFacture() + " existe déjà");
        }
        verifierMoisNonFacture(facture.getExploitation().getSiret(), facture.getMoisFacture());
        Facture enregistree = repository.save(facture);
        bons.forEach(enregistree::ajouterBon);
        return preparer(enregistree);
    }

    /** RG45 : une seule facture par exploitation et par mois. */
    private void verifierMoisNonFacture(String siret, YearMonth mois) {
        if (repository.existsByExploitationSiretAndMoisFacture(siret, mois)) {
            throw new IllegalStateException("L'exploitation " + siret
                    + " a déjà une facture pour le mois " + mois + " (RG45)");
        }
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
