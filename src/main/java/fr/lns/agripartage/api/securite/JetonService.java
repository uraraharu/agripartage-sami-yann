package fr.lns.agripartage.api.securite;

import fr.lns.agripartage.api.compte.Role;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Délivre les jetons de l'API (JWT signés HS256). Le jeton porte l'identité et le rôle du titulaire :
 * les règles d'accès (S2, S3) les lisent dans {@link #ID_PERSONNE}, {@link #MATRICULE_SALARIE} et {@link #ROLE}.
 */
@Service
public class JetonService {

    public static final String ID_PERSONNE = "idPersonne";
    public static final String MATRICULE_SALARIE = "matriculeSalarie";
    public static final String ROLE = "role";
    static final String EMETTEUR = "agripartage";

    private final JwtEncoder encodeur;
    private final JetonProprietes proprietes;

    public JetonService(JwtEncoder encodeur, JetonProprietes proprietes) {
        this.encodeur = encodeur;
        this.proprietes = proprietes;
    }

    public String delivrer(String identifiant, Integer idPersonne, String matriculeSalarie) {
        return delivrer(identifiant, idPersonne, matriculeSalarie, null);
    }

    public String delivrer(String identifiant, Integer idPersonne, String matriculeSalarie, Role role) {
        Instant maintenant = Instant.now();
        JwtClaimsSet.Builder contenu = JwtClaimsSet.builder()
                .issuer(EMETTEUR)
                .subject(identifiant)
                .issuedAt(maintenant)
                .expiresAt(maintenant.plus(proprietes.duree()));
        if (idPersonne != null) {
            contenu.claim(ID_PERSONNE, idPersonne);
        }
        if (matriculeSalarie != null) {
            contenu.claim(MATRICULE_SALARIE, matriculeSalarie);
        }
        if (role != null) {
            contenu.claim(ROLE, role.name());
        }
        JwsHeader entete = JwsHeader.with(MacAlgorithm.HS256).build();
        return encodeur.encode(JwtEncoderParameters.from(entete, contenu.build())).getTokenValue();
    }
}
