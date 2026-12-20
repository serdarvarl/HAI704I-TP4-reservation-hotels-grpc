package hai704i.hotel.serveur.depot.jpa;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import hai704i.hotel.serveur.depot.ReservationDepot;
import hai704i.hotel.serveur.domaine.Reservation;

/** Réalisation JPA/H2 du dépôt des réservations. */
@Repository
public class ReservationDepotJpa implements ReservationDepot {

    private final ReservationJpa jpa;

    ReservationDepotJpa(ReservationJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Reservation> parIdDemande(String idDemande) {
        return jpa.findByIdDemande(idDemande).map(ReservationEntite::versDomaine);
    }

    @Override
    public boolean chambrePrise(String idChambre, LocalDate arrivee, LocalDate depart) {
        return jpa.existsByIdChambreAndArriveeLessThanAndDepartGreaterThan(idChambre, depart, arrivee);
    }

    @Override
    public Reservation enregistrer(Reservation reservation) {
        jpa.save(new ReservationEntite(reservation));
        return reservation;
    }
}
