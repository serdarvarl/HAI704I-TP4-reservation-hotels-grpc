package hai704i.hotel.serveur.domaine;

import java.time.LocalDate;

/**
 * Une réservation. idDemande est la clé de rejeu choisie par l'agence :
 * elle est enregistrée avec la réservation, donc elle survit au redémarrage.
 */
public record Reservation(String reference,
                          String idDemande,
                          String idChambre,
                          LocalDate arrivee,
                          LocalDate depart,
                          String nom,
                          String prenom,
                          long prixCentimes) {
}
