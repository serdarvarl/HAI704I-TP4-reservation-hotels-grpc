package hai704i.agence;

import java.util.ArrayList;
import java.util.List;

import hai704i.agence.client.ClientHotel;
import hai704i.agence.domaine.PortHotel;
import hai704i.agence.serveur.ServiceAgence;
import hai704i.agence.service.AgenceMetier;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.protobuf.services.ProtoReflectionServiceV1;

/**
 * L'agence : cliente des hôtels (A4) et serveur gRPC pour le comparateur (A5).
 *
 * <p>Utilisation : java -jar agence.jar [fichier.properties] [--demo]
 * Sans --demo, l'agence écoute sur agence.port jusqu'à Ctrl+C.
 */
public class Application {

    public static void main(String[] args) throws Exception {
        String chemin = null;
        boolean demo = false;
        for (String a : args) {
            if (a.equals("--demo")) {
                demo = true;
            } else {
                chemin = a;
            }
        }
        Configuration config = new Configuration(chemin);

        // Un client (donc un canal) par hôtel, créé une fois pour toute la vie de l'agence.
        List<ClientHotel> clients = new ArrayList<>();
        List<PortHotel> hotels = new ArrayList<>();
        for (Configuration.AdresseHotel a : config.hotels().values()) {
            ClientHotel c = new ClientHotel(a.id(), a.adresse(), a.port(),
                    config.id(), config.secret(), config.deadlineMs());
            clients.add(c);
            hotels.add(c);
        }
        AgenceMetier metier = new AgenceMetier(hotels);

        if (demo) {
            Demonstration.lancer(metier, config, hotels.size());
            fermerTout(clients);
            return;
        }

        Server serveur = ServerBuilder.forPort(config.port())
                .addService(new ServiceAgence(metier))
                .addService(ProtoReflectionServiceV1.newInstance()) // pour que Postman découvre le contrat
                .build()
                .start();
        System.out.println("Agence " + config.id() + " : gRPC à l'écoute sur le port " + config.port()
                + ", " + hotels.size() + " hôtel(s) configuré(s), deadline " + config.deadlineMs() + " ms");

        // Arrêt propre (Ctrl+C) : on arrête le serveur puis on ferme les canaux vers les hôtels.
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            serveur.shutdown();
            fermerTout(clients);
            System.out.println("Agence " + config.id() + " arrêtée.");
        }));
        serveur.awaitTermination();
    }

    /** Ferme le canal de chaque hôtel (un canal par hôtel, créé une seule fois au démarrage). */
    private static void fermerTout(List<ClientHotel> clients) {
        for (ClientHotel client : clients) {
            client.fermer();
        }
    }
}
