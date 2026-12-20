package hai704i.agence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.umontpellier.hai704i.agence.v1.AgenceGrpc;
import fr.umontpellier.hai704i.agence.v1.Cause;
import fr.umontpellier.hai704i.agence.v1.EvenementRecherche;
import fr.umontpellier.hai704i.agence.v1.RechercherOffresRequete;
import fr.umontpellier.hai704i.agence.v1.ReserverRequete;
import fr.umontpellier.hai704i.agence.v1.Sejour;
import hai704i.agence.domaine.PortHotel;
import hai704i.agence.serveur.ServiceAgence;
import hai704i.agence.service.AgenceMetier;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;

/**
 * Test du service gRPC de l'agence, appelé à travers un VRAI stub, mais dans le même processus
 * (canal « in-process » : pas de port, pas de réseau). Même idée que ServiceAnnuaireTest de l'annexe 2.
 */
public class ServiceAgenceTest {

    private Server serveur;
    private ManagedChannel canal;
    private AgenceGrpc.AgenceBlockingStub stub;

    @BeforeEach
    void demarrer() throws Exception {
        List<PortHotel> hotels = List.of(new HotelBidon("hotel1", false), new HotelBidon("hotel2", true));
        String nom = InProcessServerBuilder.generateName();
        serveur = InProcessServerBuilder.forName(nom)
                .addService(new ServiceAgence(new AgenceMetier(hotels))).build().start();
        canal = InProcessChannelBuilder.forName(nom).build();
        stub = AgenceGrpc.newBlockingStub(canal);
    }

    @AfterEach
    void arreter() {
        canal.shutdownNow();
        serveur.shutdownNow();
    }

    private Sejour sejour() {
        return Sejour.newBuilder().setArrivee("2027-02-10").setDepart("2027-02-13").setPersonnes(2).build();
    }

    @Test
    void rechercheEnvoieUnEvenementParHotelEtNommeLEchec() {
        Iterator<EvenementRecherche> flux = stub.rechercherOffres(
                RechercherOffresRequete.newBuilder().setSejour(sejour()).build());
        List<EvenementRecherche> evenements = new ArrayList<>();
        while (flux.hasNext()) {
            evenements.add(flux.next());
        }
        assertEquals(2, evenements.size());
        for (EvenementRecherche e : evenements) {
            if (e.hasEchecHotel()) {
                assertEquals("hotel2", e.getEchecHotel().getHotelId());
                assertEquals(Cause.INDISPONIBLE, e.getEchecHotel().getCause());
            } else {
                assertEquals("hotel1", e.getOffresHotel().getHotelId());
                assertEquals("hotel1/C-1", e.getOffresHotel().getOffres(0).getIdOffre());
            }
        }
    }

    @Test
    void reserverUnHotelInconnuDonneNotFound() {
        ReserverRequete requete = ReserverRequete.newBuilder().setIdDemande("cmp-1").setIdOffre("hotel9/C-1")
                .setSejour(sejour()).setNom("Dupont").setPrenom("Jean").build();
        StatusRuntimeException e = assertThrows(StatusRuntimeException.class, () -> stub.reserver(requete));
        assertEquals(Status.Code.NOT_FOUND, e.getStatus().getCode());
    }

    @Test
    void rechercheSansSejourDonneInvalidArgument() {
        StatusRuntimeException e = assertThrows(StatusRuntimeException.class, () -> {
            Iterator<EvenementRecherche> flux = stub.rechercherOffres(RechercherOffresRequete.newBuilder().build());
            flux.hasNext();
        });
        assertEquals(Status.Code.INVALID_ARGUMENT, e.getStatus().getCode());
        assertTrue(e.getStatus().getDescription().contains("séjour"));
    }
}
