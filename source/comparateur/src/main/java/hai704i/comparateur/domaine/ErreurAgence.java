package hai704i.comparateur.domaine;

/** Ce que la couche client rend au comparateur : une cause et un détail, sans statut gRPC. */
public class ErreurAgence extends Exception {

    private final Cause causeAgence;

    public ErreurAgence(Cause cause, String detail) {
        super(detail);
        this.causeAgence = cause;
    }

    public Cause getCauseAgence() {
        return causeAgence;
    }
}
