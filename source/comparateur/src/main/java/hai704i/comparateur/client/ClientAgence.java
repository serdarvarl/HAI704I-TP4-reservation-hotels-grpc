package hai704i.comparateur.client;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

import fr.umontpellier.hai704i.agence.v1.AgenceGrpc;
import fr.umontpellier.hai704i.agence.v1.ConsulterOffreReponse;
import fr.umontpellier.hai704i.agence.v1.ConsulterOffreRequete;
import fr.umontpellier.hai704i.agence.v1.EvenementRecherche;
import fr.umontpellier.hai704i.agence.v1.ObtenirPhotoReponse;
import fr.umontpellier.hai704i.agence.v1.ObtenirPhotoRequete;
import fr.umontpellier.hai704i.agence.v1.RechercherOffresRequete;
import fr.umontpellier.hai704i.agence.v1.ReserverReponse;
import fr.umontpellier.hai704i.agence.v1.ReserverRequete;
import hai704i.comparateur.domaine.Cause;
import hai704i.comparateur.domaine.DetailOffre;
import hai704i.comparateur.domaine.EchecSource;
import hai704i.comparateur.domaine.ErreurAgence;
import hai704i.comparateur.domaine.Offre;
import hai704i.comparateur.domaine.PhotoOffre;
import hai704i.comparateur.domaine.PortAgence;
import hai704i.comparateur.domaine.Reservation;
import hai704i.comparateur.domaine.ResultatSource;
import hai704i.comparateur.domaine.Sejour;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;

/**
 * La couche client : la SEULE classe du comparateur qui connaît gRPC (messages, stubs, statuts).
 * Un canal par agence, créé une fois, fermé à l'arrêt ; une deadline à chaque appel ;
 * les statuts sont traduits en {@link Cause}, la CLI n'en voit aucun.
 */
public class ClientAgence implements PortAgence {

    private final String id;
    private final long deadlineRechercheMs;
    private final long deadlineAppelMs;
    private final ManagedChannel canal;
    private final AgenceGrpc.AgenceBlockingStub stub;

    public ClientAgence(String id, String adresse, int port, long deadlineRechercheMs, long deadlineAppelMs) {
        this.id = id;
        this.deadlineRechercheMs = deadlineRechercheMs;
        this.deadlineAppelMs = deadlineAppelMs;
        this.canal = ManagedChannelBuilder.forAddress(adresse, port).usePlaintext().build();
        this.stub = AgenceGrpc.newBlockingStub(canal);
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public void rechercher(Sejour sejour, Long prixMaxCentimes, BlockingQueue<ResultatSource> boite)
            throws ErreurAgence {
        RechercherOffresRequete.Builder requete = RechercherOffresRequete.newBuilder()
                .setSejour(versProto(sejour));
        if (prixMaxCentimes != null) {
            requete.setPrixMaxCentimes(prixMaxCentimes);
        }
        try {
            // Flux serveur : on lit les événements dès qu'ils arrivent. La deadline couvre TOUT le flux.
            Iterator<EvenementRecherche> flux = stub
                    .withDeadlineAfter(deadlineRechercheMs, TimeUnit.MILLISECONDS)
                    .rechercherOffres(requete.build());
            while (flux.hasNext()) {
                EvenementRecherche evenement = flux.next();
                if (evenement.hasOffresHotel()) {
                    List<Offre> offres = new ArrayList<>();
                    for (fr.umontpellier.hai704i.agence.v1.OffreAgence o : evenement.getOffresHotel().getOffresList()) {
                        offres.add(versOffre(o));
                    }
                    boite.add(ResultatSource.offres(id, evenement.getOffresHotel().getHotelId(), offres));
                } else if (evenement.hasEchecHotel()) {
                    EchecSource echec = new EchecSource(id, evenement.getEchecHotel().getHotelId(),
                            versCause(evenement.getEchecHotel().getCause()), evenement.getEchecHotel().getDetail());
                    boite.add(ResultatSource.echec(echec));
                }
                // un autre type d'événement viendrait d'un contrat plus récent : on l'ignore
            }
        } catch (StatusRuntimeException e) {
            throw traduire(e);
        }
    }

    @Override
    public DetailOffre consulter(Offre offre, Sejour sejour) throws ErreurAgence {
        try {
            ConsulterOffreReponse r = avecDeadline().consulterOffre(ConsulterOffreRequete.newBuilder()
                    .setIdOffre(offre.idOffre()).setSejour(versProto(sejour)).build());
            return new DetailOffre(versOffre(r.getOffre()), r.getVille(), r.getEtoiles());
        } catch (StatusRuntimeException e) {
            throw traduire(e);
        }
    }

    @Override
    public PhotoOffre photo(Offre offre) throws ErreurAgence {
        try {
            ObtenirPhotoReponse r = avecDeadline().obtenirPhoto(
                    ObtenirPhotoRequete.newBuilder().setIdOffre(offre.idOffre()).build());
            return new PhotoOffre(r.getContenu().toByteArray(), r.getTypeMedia());
        } catch (StatusRuntimeException e) {
            throw traduire(e);
        }
    }

    @Override
    public Reservation reserver(String idDemande, Offre offre, Sejour sejour, String nom, String prenom)
            throws ErreurAgence {
        try {
            ReserverReponse r = avecDeadline().reserver(ReserverRequete.newBuilder()
                    .setIdDemande(idDemande)
                    .setIdOffre(offre.idOffre())
                    .setSejour(versProto(sejour))
                    .setNom(nom)
                    .setPrenom(prenom)
                    .build());
            return new Reservation(r.getReference(), r.getPrixSejourCentimes());
        } catch (StatusRuntimeException e) {
            throw traduire(e);
        }
    }

    /** Fermeture du canal à l'arrêt du comparateur. */
    public void fermer() {
        canal.shutdown();
        try {
            if (!canal.awaitTermination(2, TimeUnit.SECONDS)) {
                canal.shutdownNow();
            }
        } catch (InterruptedException e) {
            canal.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    private AgenceGrpc.AgenceBlockingStub avecDeadline() {
        return stub.withDeadlineAfter(deadlineAppelMs, TimeUnit.MILLISECONDS);
    }

    private Offre versOffre(fr.umontpellier.hai704i.agence.v1.OffreAgence o) {
        return new Offre(id, o.getIdOffre(), o.getHotelId(), o.getHotelNom(), o.getTypeChambre(),
                o.getLits(), o.getPrixSejourCentimes());
    }

    private static fr.umontpellier.hai704i.agence.v1.Sejour versProto(Sejour s) {
        return fr.umontpellier.hai704i.agence.v1.Sejour.newBuilder()
                .setArrivee(s.arrivee()).setDepart(s.depart()).setPersonnes(s.personnes()).build();
    }

    private static Cause versCause(fr.umontpellier.hai704i.agence.v1.Cause c) {
        if (c == fr.umontpellier.hai704i.agence.v1.Cause.LENT) {
            return Cause.LENT;
        }
        if (c == fr.umontpellier.hai704i.agence.v1.Cause.INDISPONIBLE) {
            return Cause.INDISPONIBLE;
        }
        if (c == fr.umontpellier.hai704i.agence.v1.Cause.REFUSE) {
            return Cause.REFUSE;
        }
        if (c == fr.umontpellier.hai704i.agence.v1.Cause.REQUETE_INVALIDE) {
            return Cause.REQUETE_INVALIDE;
        }
        return Cause.INATTENDU;
    }

    /** Statut gRPC reçu devient une cause du comparateur (CM05, diapo 50). */
    private ErreurAgence traduire(StatusRuntimeException e) {
        Status.Code code = e.getStatus().getCode();
        String detail = e.getStatus().getDescription();
        Cause cause;
        if (code == Status.Code.DEADLINE_EXCEEDED) {
            cause = Cause.LENT;
            detail = "pas de réponse de l'agence " + id + " dans le délai";
        } else if (code == Status.Code.UNAVAILABLE) {
            cause = Cause.INDISPONIBLE;
            if (detail == null || detail.isBlank() || detail.startsWith("io exception")) {
                detail = "agence " + id + " injoignable";
            }
        } else if (code == Status.Code.UNAUTHENTICATED || code == Status.Code.PERMISSION_DENIED) {
            cause = Cause.REFUSE;
        } else if (code == Status.Code.INVALID_ARGUMENT) {
            cause = Cause.REQUETE_INVALIDE;
        } else if (code == Status.Code.NOT_FOUND) {
            cause = Cause.INTROUVABLE;
        } else if (code == Status.Code.FAILED_PRECONDITION) {
            cause = Cause.DEJA_PRISE;
        } else {
            cause = Cause.INATTENDU;
        }
        if (detail == null) {
            detail = code.name();
        }
        return new ErreurAgence(cause, detail);
    }
}
