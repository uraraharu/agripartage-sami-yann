package fr.lns.agripartage.api.connexion;

import fr.lns.agripartage.api.commun.AuthentificationRefuseeException;
import fr.lns.agripartage.api.compte.Compte;
import fr.lns.agripartage.api.compte.CompteDTO;
import fr.lns.agripartage.api.compte.CompteRepository;
import fr.lns.agripartage.api.securite.JetonService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/** Vérifie un identifiant et un mot de passe, puis délivre le jeton du compte. */
@Service
public class ConnexionService {

    static final String MESSAGE_REFUS = "Identifiant ou mot de passe incorrect";

    private final CompteRepository repository;
    private final PasswordEncoder encodeur;
    private final JetonService jetonService;
    private final String empreinteFactice;

    public ConnexionService(CompteRepository repository, PasswordEncoder encodeur, JetonService jetonService) {
        this.repository = repository;
        this.encodeur = encodeur;
        this.jetonService = jetonService;
        this.empreinteFactice = encodeur.encode(UUID.randomUUID().toString());
    }

    /**
     * Le mot de passe est comparé même si le compte n'existe pas : le temps de réponse et le message
     * ne permettent pas de deviner les identifiants existants.
     */
    @Transactional(readOnly = true)
    public JetonDTO connecter(DemandeConnexionDTO demande) {
        Optional<Compte> compte = repository.findByIdentifiant(Compte.normaliser(demande.identifiant()));
        String empreinte = compte.map(Compte::getEmpreinteMotDePasse).orElse(empreinteFactice);
        String motDePasse = demande.motDePasse() == null ? "" : demande.motDePasse();
        boolean motDePasseCorrect = encodeur.matches(motDePasse, empreinte);
        if (compte.isEmpty() || !motDePasseCorrect) {
            throw new AuthentificationRefuseeException(MESSAGE_REFUS);
        }
        CompteDTO titulaire = CompteDTO.depuis(compte.get());
        String jeton = jetonService.delivrer(
                titulaire.identifiant(), titulaire.idPersonne(), titulaire.matriculeSalarie(), titulaire.role());
        return new JetonDTO(jeton, titulaire.identifiant(), titulaire.idPersonne(), titulaire.matriculeSalarie(),
                titulaire.role());
    }
}
