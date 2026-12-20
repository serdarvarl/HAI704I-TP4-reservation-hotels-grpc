package hai704i.hotel.serveur.grpc;

import java.util.function.Supplier;

import com.google.protobuf.ByteString;
import fr.umontpellier.hai704i.hotel.v1.ConsulterOffreReponse;
import fr.umontpellier.hai704i.hotel.v1.ConsulterOffreRequete;
import fr.umontpellier.hai704i.hotel.v1.HotelGrpc;
import fr.umontpellier.hai704i.hotel.v1.ObtenirPhotoReponse;
import fr.umontpellier.hai704i.hotel.v1.ObtenirPhotoRequete;
import fr.umontpellier.hai704i.hotel.v1.RechercherOffresReponse;
import fr.umontpellier.hai704i.hotel.v1.RechercherOffresRequete;
import fr.umontpellier.hai704i.hotel.v1.ReserverReponse;
import fr.umontpellier.hai704i.hotel.v1.ReserverRequete;
import hai704i.hotel.serveur.domaine.Agence;
import hai704i.hotel.serveur.domaine.InfoHotel;
import hai704i.hotel.serveur.domaine.Photo;
import hai704i.hotel.serveur.domaine.Reservation;
import hai704i.hotel.serveur.service.RefusMetier;
import hai704i.hotel.serveur.service.RefusMetier.Motif;
import hai704i.hotel.serveur.service.ServiceOffre;
import hai704i.hotel.serveur.service.ServiceReservation;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * La couche d'accès gRPC de l'hôtel (elle tient la place du contrôleur REST du TP 3).
 *
 * <p>Elle hérite de la classe ENGENDRÉE HotelImplBase ; comme c'est un bean Spring,
 * le démarreur gRPC l'enregistre tout seul. Son travail : traduire un message en appel du
 * métier, puis le résultat ou le refus en réponse gRPC. Chaque appel se termine par
 * EXACTEMENT UN événement terminal (onCompleted ou onError).
 */
@Service
public class ServiceHotel extends HotelGrpc.HotelImplBase {

    private static final Logger JOURNAL = LoggerFactory.getLogger(ServiceHotel.class);

    private final ServiceOffre offres;
    private final ServiceReservation reservations;
    private final InfoHotel hotel;

    public ServiceHotel(ServiceOffre offres, ServiceReservation reservations, InfoHotel hotel) {
        this.offres = offres;
        this.reservations = reservations;
        this.hotel = hotel;
    }

    @Override
    public void rechercherOffres(RechercherOffresRequete r, StreamObserver<RechercherOffresReponse> reponse) {
        repondre(reponse, () -> {
            Agence agence = IdentiteAgence.AGENCE.get();
            var liste = offres.rechercher(agence, sejour(r.hasSejour(), r.getSejour()),
                    r.hasPrixMaxCentimes() ? r.getPrixMaxCentimes() : null);
            return RechercherOffresReponse.newBuilder()
                    .setHotel(Conversions.versMessage(hotel))
                    .addAllOffres(liste.stream().map(Conversions::versMessage).toList())
                    .build();
        });
    }

    @Override
    public void consulterOffre(ConsulterOffreRequete r, StreamObserver<ConsulterOffreReponse> reponse) {
        repondre(reponse, () -> {
            Agence agence = IdentiteAgence.AGENCE.get();
            var offre = offres.consulter(agence, r.getIdOffre(), sejour(r.hasSejour(), r.getSejour()));
            return ConsulterOffreReponse.newBuilder()
                    .setHotel(Conversions.versMessage(hotel))
                    .setOffre(Conversions.versMessage(offre))
                    .build();
        });
    }

    @Override
    public void obtenirPhoto(ObtenirPhotoRequete r, StreamObserver<ObtenirPhotoReponse> reponse) {
        repondre(reponse, () -> {
            Photo photo = offres.photo(r.getIdOffre());
            return ObtenirPhotoReponse.newBuilder()
                    .setContenu(ByteString.copyFrom(photo.contenu()))
                    .setTypeMedia(photo.typeMedia())
                    .build();
        });
    }

    @Override
    public void reserver(ReserverRequete r, StreamObserver<ReserverReponse> reponse) {
        repondre(reponse, () -> {
            Agence agence = IdentiteAgence.AGENCE.get();
            Reservation res = reservations.reserver(agence, r.getIdDemande(), r.getIdOffre(),
                    sejour(r.hasSejour(), r.getSejour()), r.getNom(), r.getPrenom());
            return ReserverReponse.newBuilder()
                    .setReference(res.reference())
                    .setPrixSejourCentimes(res.prixCentimes())
                    .build();
        });
    }

    // ------------------------------------------------------------- commun

    /** Un message sans séjour est une requête mal formée, pas un séjour « vide ». */
    private static hai704i.hotel.serveur.domaine.Sejour sejour(boolean present,
                                                              fr.umontpellier.hai704i.hotel.v1.Sejour s) {
        if (!present) {
            throw new RefusMetier(Motif.REQUETE_INVALIDE, "le séjour est obligatoire");
        }
        return Conversions.versMetier(s);
    }

    /**
     * Calcule la réponse, PUIS l'envoie : le calcul peut échouer, l'envoi n'est fait
     * que s'il a réussi. Ainsi onError et onCompleted ne se suivent jamais.
     */
    private static <T> void repondre(StreamObserver<T> reponse, Supplier<T> calcul) {
        T resultat;
        try {
            resultat = calcul.get();
        } catch (RuntimeException e) {
            reponse.onError(versStatut(e));
            return;
        }
        reponse.onNext(resultat);
        reponse.onCompleted();
    }

    /** Le refus métier devient un statut choisi (tableau du contrat) ; le reste devient INTERNAL. */
    static StatusRuntimeException versStatut(RuntimeException e) {
        if (e instanceof RefusMetier refus) {
            Status statut = switch (refus.motif()) {
                case NON_AUTHENTIFIE -> Status.UNAUTHENTICATED;
                case NON_AUTORISE -> Status.PERMISSION_DENIED;
                case REQUETE_INVALIDE -> Status.INVALID_ARGUMENT;
                case INTROUVABLE -> Status.NOT_FOUND;
                case DEJA_PRISE -> Status.FAILED_PRECONDITION;
                case INDISPONIBLE -> Status.UNAVAILABLE;
            };
            return statut.withDescription(refus.getMessage()).asRuntimeException();
        }
        JOURNAL.error("erreur imprévue", e);
        return Status.INTERNAL.withDescription("erreur interne du serveur").asRuntimeException();
    }
}
