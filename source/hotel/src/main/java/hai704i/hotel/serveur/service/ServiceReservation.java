package hai704i.hotel.serveur.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import hai704i.hotel.serveur.depot.ChambreDepot;
import hai704i.hotel.serveur.depot.ReservationDepot;
import hai704i.hotel.serveur.domaine.Agence;
import hai704i.hotel.serveur.domaine.Chambre;
import hai704i.hotel.serveur.domaine.Reservation;
import hai704i.hotel.serveur.domaine.Sejour;
import hai704i.hotel.serveur.service.RefusMetier.Motif;

/** Réserver, et rejouer une réservation sans la faire deux fois. */
@Service
public class ServiceReservation {

    private final ChambreDepot chambres;
    private final ReservationDepot reservations;
    private final Simulation simulation;

    ServiceReservation(ChambreDepot chambres, ReservationDepot reservations, Simulation simulation) {
        this.chambres = chambres;
        this.reservations = reservations;
        this.simulation = simulation;
    }

    /**
     * synchronized : deux demandes en même temps ne peuvent pas prendre la même chambre.
     * Le rejeu est reconnu par idDemande, lu dans la base : il survit au redémarrage.
     */
    public synchronized Reservation reserver(Agence agence, String idDemande, String idOffre,
                                             Sejour sejour, String nom, String prenom) {
        simulation.appliquer();
        if (!agence.peutReserver()) {
            throw new RefusMetier(Motif.NON_AUTORISE, "l'agence " + agence.id() + " ne peut pas réserver");
        }
        if (idDemande.isBlank() || nom.isBlank() || prenom.isBlank()) {
            throw new RefusMetier(Motif.REQUETE_INVALIDE, "id_demande, nom et prénom sont obligatoires");
        }

        // Rejeu : même clé, même réservation, aucun effet de plus.
        Optional<Reservation> dejaFaite = reservations.parIdDemande(idDemande);
        if (dejaFaite.isPresent()) {
            return dejaFaite.get();
        }

        ServiceOffre.verifier(sejour);
        Chambre chambre = chambres.parId(idOffre)
                .orElseThrow(() -> new RefusMetier(Motif.INTROUVABLE, "offre inconnue : " + idOffre));
        if (sejour.personnes() > chambre.lits()) {
            throw new RefusMetier(Motif.REQUETE_INVALIDE, "trop de personnes pour cette chambre");
        }
        if (reservations.chambrePrise(chambre.id(), sejour.arrivee(), sejour.depart())) {
            throw new RefusMetier(Motif.DEJA_PRISE, "chambre déjà réservée pour ces nuits");
        }

        long prix = ServiceOffre.prixSejour(chambre, sejour, agence);
        String reference = "R-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return reservations.enregistrer(new Reservation(reference, idDemande, chambre.id(),
                sejour.arrivee(), sejour.depart(), nom, prenom, prix));
    }
}
