package hai704i.hotel.serveur.grpc;

import java.util.List;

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
import hai704i.hotel.serveur.domaine.Offre;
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
        try {
            Agence agence = IdentiteAgence.AGENCE.get();
            Long prixMax = null;
            if (r.hasPrixMaxCentimes()) {
                prixMax = r.getPrixMaxCentimes();
            }
            List<Offre> liste = offres.rechercher(agence, sejour(r.hasSejour(), r.getSejour()), prixMax);

            RechercherOffresReponse.Builder resultat = RechercherOffresReponse.newBuilder()
                    .setHotel(Conversions.versMessage(hotel));
            for (Offre o : liste) {
                resultat.addOffres(Conversions.versMessage(o));
            }
            reponse.onNext(resultat.build());
            reponse.onCompleted();
        } catch (RuntimeException e) {
            reponse.onError(versStatut(e));
        }
    }

    @Override
    public void consulterOffre(ConsulterOffreRequete r, StreamObserver<ConsulterOffreReponse> reponse) {
        try {
            Agence agence = IdentiteAgence.AGENCE.get();
            Offre offre = offres.consulter(agence, r.getIdOffre(), sejour(r.hasSejour(), r.getSejour()));
            ConsulterOffreReponse resultat = ConsulterOffreReponse.newBuilder()
                    .setHotel(Conversions.versMessage(hotel))
                    .setOffre(Conversions.versMessage(offre))
                    .build();
            reponse.onNext(resultat);
            reponse.onCompleted();
        } catch (RuntimeException e) {
            reponse.onError(versStatut(e));
        }
    }

    @Override
    public void obtenirPhoto(ObtenirPhotoRequete r, StreamObserver<ObtenirPhotoReponse> reponse) {
        try {
            Photo photo = offres.photo(r.getIdOffre());
            ObtenirPhotoReponse resultat = ObtenirPhotoReponse.newBuilder()
                    .setContenu(ByteString.copyFrom(photo.contenu()))
                    .setTypeMedia(photo.typeMedia())
                    .build();
            reponse.onNext(resultat);
            reponse.onCompleted();
        } catch (RuntimeException e) {
            reponse.onError(versStatut(e));
        }
    }

    @Override
    public void reserver(ReserverRequete r, StreamObserver<ReserverReponse> reponse) {
        try {
            Agence agence = IdentiteAgence.AGENCE.get();
            Reservation res = reservations.reserver(agence, r.getIdDemande(), r.getIdOffre(),
                    sejour(r.hasSejour(), r.getSejour()), r.getNom(), r.getPrenom());
            ReserverReponse resultat = ReserverReponse.newBuilder()
                    .setReference(res.reference())
                    .setPrixSejourCentimes(res.prixCentimes())
                    .build();
            reponse.onNext(resultat);
            reponse.onCompleted();
        } catch (RuntimeException e) {
            // Le calcul est fini AVANT l'envoi : onError et onCompleted ne se suivent jamais.
            reponse.onError(versStatut(e));
        }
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

    /** Le refus métier devient un statut choisi (tableau du contrat) ; le reste devient INTERNAL. */
    static StatusRuntimeException versStatut(RuntimeException e) {
        if (!(e instanceof RefusMetier)) {
            JOURNAL.error("erreur imprévue", e);
            return Status.INTERNAL.withDescription("erreur interne du serveur").asRuntimeException();
        }
        RefusMetier refus = (RefusMetier) e;
        Motif motif = refus.motif();
        Status statut;
        if (motif == Motif.NON_AUTHENTIFIE) {
            statut = Status.UNAUTHENTICATED;
        } else if (motif == Motif.NON_AUTORISE) {
            statut = Status.PERMISSION_DENIED;
        } else if (motif == Motif.REQUETE_INVALIDE) {
            statut = Status.INVALID_ARGUMENT;
        } else if (motif == Motif.INTROUVABLE) {
            statut = Status.NOT_FOUND;
        } else if (motif == Motif.DEJA_PRISE) {
            statut = Status.FAILED_PRECONDITION;
        } else {
            statut = Status.UNAVAILABLE; // INDISPONIBLE
        }
        return statut.withDescription(refus.getMessage()).asRuntimeException();
    }
}
