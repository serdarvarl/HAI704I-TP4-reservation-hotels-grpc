package hai704i.hotel.serveur.depot;

import java.time.LocalDate;
import java.util.Optional;

import hai704i.hotel.serveur.domaine.Reservation;

/** Ce que le métier voit du stockage des réservations. */
public interface ReservationDepot {

    /** Sert au rejeu : retrouve la réservation déjà faite pour cette clé. */
    Optional<Reservation> parIdDemande(String idDemande);

    /** Vrai si la chambre est déjà prise pour au moins une nuit de [arrivee, depart). */
    boolean chambrePrise(String idChambre, LocalDate arrivee, LocalDate depart);

    Reservation enregistrer(Reservation reservation);
}
