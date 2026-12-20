package hai704i.comparateur.domaine;

import java.util.concurrent.BlockingQueue;

/**
 * Ce que le comparateur attend d'une agence. Aucune classe gRPC ici :
 * ni message, ni statut, ni canal. Cela se teste sans réseau.
 */
public interface PortAgence {

    String id();

    /**
     * Cherche des offres. Chaque résultat (les offres d'un hôtel OU l'échec d'un hôtel) est déposé dans
     * la boîte dès qu'il arrive. Rend la main quand l'agence a tout envoyé ; si l'agence entière est
     * absente ou trop lente, lève une {@link ErreurAgence}.
     */
    void rechercher(Sejour sejour, Long prixMaxCentimes, BlockingQueue<ResultatSource> boite)
            throws ErreurAgence;

    DetailOffre consulter(Offre offre, Sejour sejour) throws ErreurAgence;

    PhotoOffre photo(Offre offre) throws ErreurAgence;

    /** idDemande : la clé de rejeu, choisie par le comparateur, qui voyage jusqu'à l'hôtel. */
    Reservation reserver(String idDemande, Offre offre, Sejour sejour, String nom, String prenom)
            throws ErreurAgence;
}
