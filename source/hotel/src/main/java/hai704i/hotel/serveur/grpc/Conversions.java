package hai704i.hotel.serveur.grpc;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import fr.umontpellier.hai704i.hotel.v1.InfoHotel;
import fr.umontpellier.hai704i.hotel.v1.Offre;
import fr.umontpellier.hai704i.hotel.v1.Sejour;
import hai704i.hotel.serveur.service.RefusMetier;
import hai704i.hotel.serveur.service.RefusMetier.Motif;

/**
 * Passage entre les messages du contrat (paquet engendré) et les types du métier.
 * Les types du métier sont écrits avec leur paquet complet : ils portent les mêmes noms.
 */
final class Conversions {

    private Conversions() {
    }

    /** Un séjour reçu : les dates doivent être des dates ISO aaaa-mm-jj, sinon REQUETE_INVALIDE. */
    static hai704i.hotel.serveur.domaine.Sejour versMetier(Sejour s) {
        try {
            return new hai704i.hotel.serveur.domaine.Sejour(
                    LocalDate.parse(s.getArrivee()), LocalDate.parse(s.getDepart()), s.getPersonnes());
        } catch (DateTimeParseException e) {
            throw new RefusMetier(Motif.REQUETE_INVALIDE, "date invalide (attendu aaaa-mm-jj)");
        }
    }

    static Offre versMessage(hai704i.hotel.serveur.domaine.Offre o) {
        return Offre.newBuilder()
                .setIdOffre(o.idOffre())
                .setTypeChambre(o.typeChambre())
                .setLits(o.lits())
                .setPrixSejourCentimes(o.prixSejourCentimes())
                .setPetitDejeunerInclus(o.petitDejeunerInclus())
                .build();
    }

    static InfoHotel versMessage(hai704i.hotel.serveur.domaine.InfoHotel h) {
        return InfoHotel.newBuilder()
                .setNom(h.nom())
                .setPays(h.pays())
                .setVille(h.ville())
                .setRue(h.rue())
                .setNumero(h.numero())
                .setEtoiles(h.etoiles())
                .build();
    }
}
