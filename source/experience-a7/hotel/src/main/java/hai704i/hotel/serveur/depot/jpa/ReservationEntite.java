package hai704i.hotel.serveur.depot.jpa;

import java.time.LocalDate;

import hai704i.hotel.serveur.domaine.Reservation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Entité de persistance d'une réservation. id_demande est unique : c'est la clé de rejeu. */
@Entity
@Table(name = "reservation")
public class ReservationEntite {

    @Id
    private String reference;
    @Column(name = "id_demande", unique = true, nullable = false)
    private String idDemande;
    @Column(name = "id_chambre")
    private String idChambre;
    @Column(name = "date_arrivee")
    private LocalDate arrivee;
    @Column(name = "date_depart")
    private LocalDate depart;
    private String nom;
    private String prenom;
    private long prixCentimes;

    /** Exigé par JPA. */
    protected ReservationEntite() {
    }

    public ReservationEntite(Reservation r) {
        this.reference = r.reference();
        this.idDemande = r.idDemande();
        this.idChambre = r.idChambre();
        this.arrivee = r.arrivee();
        this.depart = r.depart();
        this.nom = r.nom();
        this.prenom = r.prenom();
        this.prixCentimes = r.prixCentimes();
    }

    public Reservation versDomaine() {
        return new Reservation(reference, idDemande, idChambre, arrivee, depart, nom, prenom, prixCentimes);
    }
}
