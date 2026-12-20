package hai704i.agence.client;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import fr.umontpellier.hai704i.hotel.v1.ConsulterOffreReponse;
import fr.umontpellier.hai704i.hotel.v1.ConsulterOffreRequete;
import fr.umontpellier.hai704i.hotel.v1.HotelGrpc;
import fr.umontpellier.hai704i.hotel.v1.ObtenirPhotoReponse;
import fr.umontpellier.hai704i.hotel.v1.ObtenirPhotoRequete;
import fr.umontpellier.hai704i.hotel.v1.Offre;
import fr.umontpellier.hai704i.hotel.v1.RechercherOffresReponse;
import fr.umontpellier.hai704i.hotel.v1.RechercherOffresRequete;
import fr.umontpellier.hai704i.hotel.v1.ReserverReponse;
import fr.umontpellier.hai704i.hotel.v1.ReserverRequete;
import hai704i.agence.domaine.Cause;
import hai704i.agence.domaine.DetailOffre;
import hai704i.agence.domaine.ErreurHotel;
import hai704i.agence.domaine.OffreAgence;
import hai704i.agence.domaine.PhotoOffre;
import hai704i.agence.domaine.PortHotel;
import hai704i.agence.domaine.Reservation;
import hai704i.agence.domaine.Sejour;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.MetadataUtils;

/**
 * Le client gRPC d'UN hôtel. C'est la seule classe de l'agence qui connaît gRPC pour parler aux hôtels.
 *
 * <ul>
 *   <li>un canal par hôtel, créé UNE fois ici, réutilisé à chaque appel, fermé par {@link #fermer()} ;</li>
 *   <li>l'identité de l'agence (agence-id, agence-secret) est jointe à chaque appel par un intercepteur ;
 *       le secret n'est jamais écrit dans un journal ;</li>
 *   <li>une deadline à CHAQUE appel ;</li>
 *   <li>les statuts reçus sont traduits en {@link Cause}.</li>
 * </ul>
 */
public class ClientHotel implements PortHotel {

    private static final Metadata.Key<String> ID =
            Metadata.Key.of("agence-id", Metadata.ASCII_STRING_MARSHALLER);
    private static final Metadata.Key<String> SECRET =
            Metadata.Key.of("agence-secret", Metadata.ASCII_STRING_MARSHALLER);

    private final String id;
    private final long deadlineMs;
    private final ManagedChannel canal;
    private final HotelGrpc.HotelBlockingStub stub;

    public ClientHotel(String id, String adresse, int port,
                       String agenceId, String agenceSecret, long deadlineMs) {
        this.id = id;
        this.deadlineMs = deadlineMs;
        // Texte clair : c'est la partie A (le TLS est le bonus D).
        this.canal = ManagedChannelBuilder.forAddress(adresse, port).usePlaintext().build();
        Metadata identite = new Metadata();
        identite.put(ID, agenceId);
        identite.put(SECRET, agenceSecret);
        this.stub = HotelGrpc.newBlockingStub(canal)
                .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(identite));
    }

    @Override
    public String id() {
        return id;
    }

    /** Un stub avec sa deadline : posée À CHAQUE appel (un stub est léger, le canal est réutilisé). */
    private HotelGrpc.HotelBlockingStub avecDeadline() {
        return stub.withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS);
    }

    @Override
    public List<OffreAgence> rechercher(Sejour sejour, Long prixMaxCentimes) throws ErreurHotel {
        RechercherOffresRequete.Builder requete = RechercherOffresRequete.newBuilder()
                .setSejour(versProto(sejour));
        if (prixMaxCentimes != null) {
            requete.setPrixMaxCentimes(prixMaxCentimes);
        }
        try {
            RechercherOffresReponse reponse = avecDeadline().rechercherOffres(requete.build());
            List<OffreAgence> offres = new ArrayList<>();
            for (Offre o : reponse.getOffresList()) {
                offres.add(versOffre(o, reponse.getHotel().getNom()));
            }
            return offres;
        } catch (StatusRuntimeException e) {
            throw traduire(e);
        }
    }

    @Override
    public DetailOffre consulter(String idOffreHotel, Sejour sejour) throws ErreurHotel {
        try {
            ConsulterOffreReponse r = avecDeadline().consulterOffre(ConsulterOffreRequete.newBuilder()
                    .setIdOffre(idOffreHotel).setSejour(versProto(sejour)).build());
            return new DetailOffre(versOffre(r.getOffre(), r.getHotel().getNom()),
                    r.getHotel().getVille(), r.getHotel().getEtoiles());
        } catch (StatusRuntimeException e) {
            throw traduire(e);
        }
    }

    @Override
    public PhotoOffre photo(String idOffreHotel) throws ErreurHotel {
        try {
            ObtenirPhotoReponse r = avecDeadline().obtenirPhoto(
                    ObtenirPhotoRequete.newBuilder().setIdOffre(idOffreHotel).build());
            return new PhotoOffre(r.getContenu().toByteArray(), r.getTypeMedia());
        } catch (StatusRuntimeException e) {
            throw traduire(e);
        }
    }

    @Override
    public Reservation reserver(String idDemande, String idOffreHotel, Sejour sejour,
                                String nom, String prenom) throws ErreurHotel {
        try {
            // id_demande est transmis tel quel : si la demande est rejouée, l'hôtel rend la même référence.
            ReserverReponse r = avecDeadline().reserver(ReserverRequete.newBuilder()
                    .setIdDemande(idDemande)
                    .setIdOffre(idOffreHotel)
                    .setSejour(versProto(sejour))
                    .setNom(nom)
                    .setPrenom(prenom)
                    .build());
            return new Reservation(r.getReference(), r.getPrixSejourCentimes());
        } catch (StatusRuntimeException e) {
            throw traduire(e);
        }
    }

    /** Ferme le canal à l'arrêt de l'agence. */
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

    private OffreAgence versOffre(Offre o, String nomHotel) {
        return new OffreAgence(id, nomHotel, o.getIdOffre(), o.getTypeChambre(), o.getLits(),
                o.getPrixSejourCentimes());
    }

    private static fr.umontpellier.hai704i.hotel.v1.Sejour versProto(Sejour s) {
        return fr.umontpellier.hai704i.hotel.v1.Sejour.newBuilder()
                .setArrivee(s.arrivee())
                .setDepart(s.depart())
                .setPersonnes(s.personnes())
                .build();
    }

    /**
     * Statut gRPC reçu devient une cause du vocabulaire de l'agence (CM05, diapo 50 :
     * situation, statut, action du client). Le texte du statut est gardé dans l'erreur :
     * rien n'est caché à l'appelant.
     */
    private ErreurHotel traduire(StatusRuntimeException e) {
        Status.Code code = e.getStatus().getCode();
        String detail = e.getStatus().getDescription();
        Cause cause;
        if (code == Status.Code.DEADLINE_EXCEEDED) {
            cause = Cause.LENT;
            detail = "pas de réponse en " + deadlineMs + " ms";
        } else if (code == Status.Code.UNAVAILABLE) {
            cause = Cause.INDISPONIBLE;
            if (detail == null || detail.isBlank() || detail.startsWith("io exception")) {
                detail = "hôtel injoignable";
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
        return new ErreurHotel(cause, code.name(), detail);
    }
}
