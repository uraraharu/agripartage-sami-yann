package fr.lns.agripartage.api.compte;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/** Au premier démarrage, crée le compte d'administration sans lequel personne ne pourrait se connecter. */
@Component
@EnableConfigurationProperties(CompteInitialProprietes.class)
public class CompteInitial implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(CompteInitial.class);

    private final CompteService service;
    private final CompteInitialProprietes proprietes;

    public CompteInitial(CompteService service, CompteInitialProprietes proprietes) {
        this.service = service;
        this.proprietes = proprietes;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        if (!proprietes.estRenseigne()) {
            if (service.aucunCompte()) {
                LOG.warn("Aucun compte en base : renseignez ADMIN_MOT_DE_PASSE pour créer le compte d'administration");
            }
            return;
        }
        if (service.creerAdministrationSiAucunCompte(proprietes.identifiant(), proprietes.motDePasse())) {
            LOG.info("Compte d'administration « {} » créé", proprietes.identifiant());
        }
    }
}
