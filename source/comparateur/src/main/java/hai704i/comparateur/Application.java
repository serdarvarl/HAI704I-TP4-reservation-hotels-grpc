package hai704i.comparateur;

import java.util.ArrayList;
import java.util.List;

import hai704i.comparateur.client.ClientAgence;
import hai704i.comparateur.domaine.PortAgence;
import hai704i.comparateur.service.Comparateur;

/**
 * Le comparateur : la CLI du client final. Il assemble les clients des agences (un canal par agence,
 * créé une fois), lance la CLI, puis ferme les canaux.
 *
 * <p>Utilisation : java -jar comparateur.jar [fichier.properties]
 */
public class Application {

    public static void main(String[] args) throws Exception {
        Configuration config = new Configuration(args.length > 0 ? args[0] : null);

        List<ClientAgence> clients = new ArrayList<>();
        List<PortAgence> agences = new ArrayList<>();
        for (Configuration.AdresseAgence a : config.agences().values()) {
            ClientAgence c = new ClientAgence(a.id(), a.adresse(), a.port(),
                    config.deadlineRechercheMs(), config.deadlineAppelMs());
            clients.add(c);
            agences.add(c);
        }
        Comparateur comparateur = new Comparateur(agences);
        try {
            new Cli(comparateur).lancer();
        } finally {
            for (ClientAgence client : clients) {
                client.fermer();
            }
        }
    }
}
