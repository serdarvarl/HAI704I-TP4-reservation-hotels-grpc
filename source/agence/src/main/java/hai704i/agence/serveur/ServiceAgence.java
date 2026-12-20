package hai704i.agence.serveur;

import com.google.protobuf.ByteString;
import fr.umontpellier.hai704i.agence.v1.AgenceGrpc;
import fr.umontpellier.hai704i.agence.v1.ConsulterOffreReponse;
import fr.umontpellier.hai704i.agence.v1.ConsulterOffreRequete;
import fr.umontpellier.hai704i.agence.v1.EvenementRecherche;
import fr.umontpellier.hai704i.agence.v1.ObtenirPhotoReponse;
import fr.umontpellier.hai704i.agence.v1.ObtenirPhotoRequete;
import fr.umontpellier.hai704i.agence.v1.OffreAgence;
import fr.umontpellier.hai704i.agence.v1.OffresHotel;
import fr.umontpellier.hai704i.agence.v1.RechercherOffresRequete;
import fr.umontpellier.hai704i.agence.v1.ReserverReponse;
import fr.umontpellier.hai704i.agence.v1.ReserverRequete;
import hai704i.agence.domaine.DetailOffre;
import hai704i.agence.domaine.ErreurHotel;
import hai704i.agence.domaine.PhotoOffre;
import hai704i.agence.domaine.Reservation;
import hai704i.agence.domaine.ResultatHotel;
import hai704i.agence.service.AgenceMetier;
import hai704i.agence.service.RechercheAgence;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;

/**
 * Le service gRPC de l'agence, pour le comparateur. Il ne contient AUCUN métier :
 * il convertit les messages, appelle {@link AgenceMetier} et traduit les erreurs en statuts.
 * Chaque appel se termine par UN SEUL événement final : onCompleted OU onError.
 */
public class ServiceAgence extends AgenceGrpc.AgenceImplBase {

    private final AgenceMetier metier;

    public ServiceAgence(AgenceMetier metier) {
        this.metier = metier;
    }

    /**
     * Flux serveur : on envoie UN événement par hôtel, dès que cet hôtel a répondu (ou échoué).
     * Si le comparateur abandonne, on le voit avec isCancelled() et on arrête d'envoyer.
     */
    @Override
    public void rechercherOffres(RechercherOffresRequete requete, StreamObserver<EvenementRecherche> sortie) {
        ServerCallStreamObserver<EvenementRecherche> flux = (ServerCallStreamObserver<EvenementRecherche>) sortie;
        flux.setOnCancelHandler(() -> journal("RechercherOffres : le comparateur a abandonné, envoi arrêté"));
        if (!requete.hasSejour()) {
            flux.onError(Status.INVALID_ARGUMENT.withDescription("le séjour est obligatoire").asRuntimeException());
            return;
        }
        Long prixMax = null;
        if (requete.hasPrixMaxCentimes()) {
            prixMax = requete.getPrixMaxCentimes();
        }
        journal("-> RechercherOffres");

        RechercheAgence recherche = metier.lancerRecherche(versDomaine(requete.getSejour()), prixMax);
        int recus = 0;
        try {
            // On attend les résultats un par un ; toutes les 100 ms on regarde si le comparateur est parti.
            while (recus < recherche.nombreHotels() && !flux.isCancelled()) {
                ResultatHotel resultat = recherche.attendreSuivant(100);
                if (resultat != null) {
                    recus++;
                    if (!flux.isCancelled()) {
                        flux.onNext(versEvenement(resultat));
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            recherche.arreter();
            flux.onError(Status.CANCELLED.withDescription("recherche interrompue").asRuntimeException());
            return;
        }

        if (flux.isCancelled()) {
            recherche.arreter();
            journal("<- RechercherOffres CANCELLED (rien de plus envoyé)");
        } else {
            flux.onCompleted();
            journal("<- RechercherOffres OK");
        }
    }

    @Override
    public void consulterOffre(ConsulterOffreRequete requete, StreamObserver<ConsulterOffreReponse> sortie) {
        if (!requete.hasSejour()) {
            sortie.onError(Status.INVALID_ARGUMENT.withDescription("le séjour est obligatoire").asRuntimeException());
            return;
        }
        journal("-> ConsulterOffre");
        try {
            DetailOffre d = metier.consulter(requete.getIdOffre(), versDomaine(requete.getSejour()));
            ConsulterOffreReponse reponse = ConsulterOffreReponse.newBuilder()
                    .setOffre(versOffre(d.offre()))
                    .setVille(texte(d.ville()))
                    .setEtoiles(d.etoiles())
                    .build();
            sortie.onNext(reponse);
            sortie.onCompleted();
            journal("<- ConsulterOffre OK");
        } catch (ErreurHotel e) {
            terminerEnErreur("ConsulterOffre", sortie, e);
        }
    }

    @Override
    public void obtenirPhoto(ObtenirPhotoRequete requete, StreamObserver<ObtenirPhotoReponse> sortie) {
        journal("-> ObtenirPhoto");
        try {
            PhotoOffre p = metier.photo(requete.getIdOffre());
            ObtenirPhotoReponse reponse = ObtenirPhotoReponse.newBuilder()
                    .setContenu(ByteString.copyFrom(p.contenu()))
                    .setTypeMedia(texte(p.typeMedia()))
                    .build();
            sortie.onNext(reponse);
            sortie.onCompleted();
            journal("<- ObtenirPhoto OK");
        } catch (ErreurHotel e) {
            terminerEnErreur("ObtenirPhoto", sortie, e);
        }
    }

    /** La réservation passe par l'agence ; id_demande part vers l'hôtel inchangé (rejeu sans doublon). */
    @Override
    public void reserver(ReserverRequete requete, StreamObserver<ReserverReponse> sortie) {
        if (!requete.hasSejour()) {
            sortie.onError(Status.INVALID_ARGUMENT.withDescription("le séjour est obligatoire").asRuntimeException());
            return;
        }
        journal("-> Reserver id_demande=" + requete.getIdDemande());
        try {
            Reservation r = metier.reserver(requete.getIdDemande(), requete.getIdOffre(),
                    versDomaine(requete.getSejour()), requete.getNom(), requete.getPrenom());
            ReserverReponse reponse = ReserverReponse.newBuilder()
                    .setReference(r.reference())
                    .setPrixSejourCentimes(r.prixSejourCentimes())
                    .build();
            sortie.onNext(reponse);
            sortie.onCompleted();
            journal("<- Reserver OK " + r.reference());
        } catch (ErreurHotel e) {
            terminerEnErreur("Reserver", sortie, e);
        }
    }

    // ---------- conversions et statuts ----------

    private void terminerEnErreur(String methode, StreamObserver<?> sortie, ErreurHotel e) {
        StatusRuntimeException statut = versStatut(e);
        journal("<- " + methode + " " + statut.getStatus().getCode());
        sortie.onError(statut);
    }

    /**
     * Cause côté agence devient le statut rendu au comparateur (CM05, diapo 50).
     * Le comparateur sait ainsi si un hôtel est lent, injoignable ou s'il refuse l'agence.
     */
    static StatusRuntimeException versStatut(ErreurHotel e) {
        hai704i.agence.domaine.Cause cause = e.getCauseHotel();
        Status statut;
        if (cause == hai704i.agence.domaine.Cause.LENT) {
            statut = Status.DEADLINE_EXCEEDED;
        } else if (cause == hai704i.agence.domaine.Cause.INDISPONIBLE) {
            statut = Status.UNAVAILABLE;
        } else if (cause == hai704i.agence.domaine.Cause.REFUSE) {
            statut = Status.PERMISSION_DENIED;
        } else if (cause == hai704i.agence.domaine.Cause.REQUETE_INVALIDE) {
            statut = Status.INVALID_ARGUMENT;
        } else if (cause == hai704i.agence.domaine.Cause.INTROUVABLE) {
            statut = Status.NOT_FOUND;
        } else if (cause == hai704i.agence.domaine.Cause.DEJA_PRISE) {
            statut = Status.FAILED_PRECONDITION;
        } else {
            statut = Status.INTERNAL;
        }
        return statut.withDescription(e.getMessage()).asRuntimeException();
    }

    /** Les offres d'un hôtel OU l'échec d'un hôtel, dans un seul type de message. */
    private static EvenementRecherche versEvenement(ResultatHotel r) {
        if (r.aEchoue()) {
            fr.umontpellier.hai704i.agence.v1.EchecHotel echec =
                    fr.umontpellier.hai704i.agence.v1.EchecHotel.newBuilder()
                            .setHotelId(r.hotelId())
                            .setCause(versCause(r.echec().cause()))
                            .setDetail(texte(r.echec().detail()))
                            .build();
            return EvenementRecherche.newBuilder().setEchecHotel(echec).build();
        }
        OffresHotel.Builder offres = OffresHotel.newBuilder().setHotelId(r.hotelId());
        for (hai704i.agence.domaine.OffreAgence o : r.offres()) {
            offres.addOffres(versOffre(o));
        }
        return EvenementRecherche.newBuilder().setOffresHotel(offres).build();
    }

    private static fr.umontpellier.hai704i.agence.v1.Cause versCause(hai704i.agence.domaine.Cause c) {
        if (c == hai704i.agence.domaine.Cause.LENT) {
            return fr.umontpellier.hai704i.agence.v1.Cause.LENT;
        }
        if (c == hai704i.agence.domaine.Cause.INDISPONIBLE) {
            return fr.umontpellier.hai704i.agence.v1.Cause.INDISPONIBLE;
        }
        if (c == hai704i.agence.domaine.Cause.REFUSE) {
            return fr.umontpellier.hai704i.agence.v1.Cause.REFUSE;
        }
        if (c == hai704i.agence.domaine.Cause.REQUETE_INVALIDE) {
            return fr.umontpellier.hai704i.agence.v1.Cause.REQUETE_INVALIDE;
        }
        return fr.umontpellier.hai704i.agence.v1.Cause.INATTENDU;
    }

    private static OffreAgence versOffre(hai704i.agence.domaine.OffreAgence o) {
        return OffreAgence.newBuilder()
                .setIdOffre(o.identifiant())
                .setHotelId(o.hotelId())
                .setHotelNom(texte(o.hotelNom()))
                .setTypeChambre(texte(o.typeChambre()))
                .setLits(o.lits())
                .setPrixSejourCentimes(o.prixSejourCentimes())
                .build();
    }

    private static hai704i.agence.domaine.Sejour versDomaine(fr.umontpellier.hai704i.agence.v1.Sejour s) {
        return new hai704i.agence.domaine.Sejour(s.getArrivee(), s.getDepart(), s.getPersonnes());
    }

    /** Un champ protobuf ne peut pas être null : on met une chaîne vide. */
    private static String texte(String s) {
        if (s == null) {
            return "";
        }
        return s;
    }

    private static void journal(String message) {
        System.out.println(java.time.LocalTime.now().withNano(0) + " " + message);
    }
}
