package hai704i.hotel.serveur.depot.jpa;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data fabrique ces deux requêtes à partir de leur nom. */
public interface ReservationJpa extends JpaRepository<ReservationEntite, String> {

    Optional<ReservationEntite> findByIdDemande(String idDemande);

    /** Deux séjours se chevauchent si : arrivée existante < départ demandé ET départ existant > arrivée demandée. */
    boolean existsByIdChambreAndArriveeLessThanAndDepartGreaterThan(String idChambre, LocalDate depart, LocalDate arrivee);
}
