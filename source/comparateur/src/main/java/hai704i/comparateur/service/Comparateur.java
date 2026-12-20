package hai704i.comparateur.service;

import java.util.List;

import hai704i.comparateur.domaine.Cause;
import hai704i.comparateur.domaine.DetailOffre;
import hai704i.comparateur.domaine.ErreurAgence;
import hai704i.comparateur.domaine.Offre;
import hai704i.comparateur.domaine.PhotoOffre;
import hai704i.comparateur.domaine.PortAgence;
import hai704i.comparateur.domaine.Reservation;
import hai704i.comparateur.domaine.Sejour;

/**
 * Le métier du comparateur, sans gRPC : chercher chez toutes les agences en même temps,
 * puis consulter, voir la photo et réserver une offre.
 * Une agence absente donne un échec nommé : elle n'empêche pas les autres de répondre
 * (exactement comme l'agence survit à un hôtel absent).
 */
public class Comparateur {

    private final List<PortAgence> agences;

    public Comparateur(List<PortAgence> agences) {
        this.agences = agences;
    }

    /** Démarre la recherche ; l'appelant lit ensuite les résultats dans l'objet {@link Recherche}. */
    public Recherche lancerRecherche(Sejour sejour, Long prixMaxCentimes) {
        return new Recherche(agences, sejour, prixMaxCentimes);
    }

    public DetailOffre consulter(Offre offre, Sejour sejour) throws ErreurAgence {
        return trouverAgence(offre).consulter(offre, sejour);
    }

    public PhotoOffre photo(Offre offre) throws ErreurAgence {
        return trouverAgence(offre).photo(offre);
    }

    /** L'idDemande vient de l'appelant : le rejouer avec le même rend la même référence. */
    public Reservation reserver(String idDemande, Offre offre, Sejour sejour, String nom, String prenom)
            throws ErreurAgence {
        return trouverAgence(offre).reserver(idDemande, offre, sejour, nom, prenom);
    }

    private PortAgence trouverAgence(Offre offre) throws ErreurAgence {
        for (PortAgence agence : agences) {
            if (agence.id().equals(offre.agenceId())) {
                return agence;
            }
        }
        throw new ErreurAgence(Cause.INTROUVABLE, "agence inconnue : " + offre.agenceId());
    }
}
