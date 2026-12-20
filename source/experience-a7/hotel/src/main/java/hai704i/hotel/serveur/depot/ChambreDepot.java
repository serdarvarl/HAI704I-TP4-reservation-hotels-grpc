package hai704i.hotel.serveur.depot;

import java.util.List;
import java.util.Optional;

import hai704i.hotel.serveur.domaine.Chambre;

/** Ce que le métier voit du stockage des chambres. */
public interface ChambreDepot {

    List<Chambre> toutes();

    Optional<Chambre> parId(String id);

    Chambre enregistrer(Chambre chambre);
}
