package hai704i.hotel.serveur.depot.jpa;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import hai704i.hotel.serveur.depot.ChambreDepot;
import hai704i.hotel.serveur.domaine.Chambre;

/** Réalisation JPA/H2 du dépôt des chambres. */
@Repository
public class ChambreDepotJpa implements ChambreDepot {

    private final ChambreJpa jpa;

    ChambreDepotJpa(ChambreJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Chambre> toutes() {
        List<Chambre> resultat = new ArrayList<>();
        for (ChambreEntite entite : jpa.findAll(Sort.by("id"))) {
            resultat.add(entite.versDomaine());
        }
        return resultat;
    }

    @Override
    public Optional<Chambre> parId(String id) {
        return jpa.findById(id).map(ChambreEntite::versDomaine);
    }

    @Override
    public Chambre enregistrer(Chambre chambre) {
        jpa.save(new ChambreEntite(chambre));
        return chambre;
    }
}
