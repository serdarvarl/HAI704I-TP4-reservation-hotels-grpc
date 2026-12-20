package hai704i.agence.domaine;

/**
 * Ce que la couche client rend à l'agence quand l'hôtel n'a pas répondu normalement.
 * Elle garde le statut d'origine (texte) pour que rien ne soit caché à l'appelant,
 * mais l'agence raisonne sur la cause.
 */
public class ErreurHotel extends Exception {

    private final Cause cause_;
    private final String statut;

    public ErreurHotel(Cause cause, String statut, String detail) {
        super(detail);
        this.cause_ = cause;
        this.statut = statut;
    }

    public Cause getCauseHotel() {
        return cause_;
    }

    /** Le statut gRPC reçu, par exemple « DEADLINE_EXCEEDED ». */
    public String getStatut() {
        return statut;
    }
}
