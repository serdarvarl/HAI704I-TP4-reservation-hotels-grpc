package hai704i.hotel.serveur.service;

/**
 * Un refus du métier : la couche gRPC le traduira en statut (voir le tableau du contrat).
 * Le métier ne connaît pas gRPC : il dit seulement POURQUOI il refuse.
 */
public class RefusMetier extends RuntimeException {

    public enum Motif {
        NON_AUTHENTIFIE,   // agence absente ou secret faux
        NON_AUTORISE,      // agence connue, mais sans le droit de cette opération
        REQUETE_INVALIDE,  // dates incohérentes, nombre de personnes impossible, champ manquant
        INTROUVABLE,       // offre ou chambre inconnue
        DEJA_PRISE,        // chambre déjà réservée pour ces nuits
        INDISPONIBLE       // hôtel en panne (simulée)
    }

    private final Motif motif;

    public RefusMetier(Motif motif, String message) {
        super(message);
        this.motif = motif;
    }

    public Motif motif() {
        return motif;
    }
}
