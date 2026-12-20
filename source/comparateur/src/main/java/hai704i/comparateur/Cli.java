package hai704i.comparateur;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;

import hai704i.comparateur.domaine.Classement;
import hai704i.comparateur.domaine.DetailOffre;
import hai704i.comparateur.domaine.EchecSource;
import hai704i.comparateur.domaine.ErreurAgence;
import hai704i.comparateur.domaine.Offre;
import hai704i.comparateur.domaine.PhotoOffre;
import hai704i.comparateur.domaine.Reservation;
import hai704i.comparateur.domaine.ResultatSource;
import hai704i.comparateur.domaine.Sejour;
import hai704i.comparateur.service.Comparateur;
import hai704i.comparateur.service.Recherche;

/**
 * L'interface en ligne de commande. Elle ne construit AUCUN message gRPC et ne connaît AUCUN statut :
 * elle parle uniquement au {@link Comparateur} avec des objets du domaine.
 *
 * <p>Parcours : chercher, consulter, photo, reserver, rejouer.
 */
public class Cli {

    private final Comparateur comparateur;

    // ce dont on se souvient entre deux commandes
    private Sejour dernierSejour;
    private List<Offre> dernieresOffres = new ArrayList<>();
    // la dernière réservation, gardée pour pouvoir la rejouer avec le MÊME id_demande
    private String dernierIdDemande;
    private Offre dernierOffreReservee;
    private String dernierNom;
    private String dernierPrenom;

    public Cli(Comparateur comparateur) {
        this.comparateur = comparateur;
    }

    public void lancer() {
        System.out.println("Comparateur d'hôtels. Tapez « aide » pour la liste des commandes.");
        Scanner entree = new Scanner(System.in);
        while (true) {
            System.out.print("> ");
            if (!entree.hasNextLine()) {
                break;
            }
            String ligne = entree.nextLine().trim();
            if (ligne.isEmpty()) {
                continue;
            }
            String[] mots = ligne.split("\\s+");
            String commande = mots[0];
            try {
                if (commande.equals("quitter")) {
                    break;
                } else if (commande.equals("aide")) {
                    aide();
                } else if (commande.equals("chercher")) {
                    chercher(mots);
                } else if (commande.equals("consulter")) {
                    consulter(mots);
                } else if (commande.equals("photo")) {
                    photo(mots);
                } else if (commande.equals("reserver")) {
                    reserver(mots);
                } else if (commande.equals("rejouer")) {
                    rejouer();
                } else {
                    System.out.println("Commande inconnue. Tapez « aide ».");
                }
            } catch (ErreurAgence e) {
                // la cause en clair, jamais un statut gRPC ni une exception brute
                System.out.println("Refusé ou impossible : " + e.getCauseAgence() + " - " + e.getMessage());
            } catch (NumberFormatException e) {
                System.out.println("Un nombre est attendu. Tapez « aide ».");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private void aide() {
        System.out.println("  chercher <arrivee> <depart> <personnes> [prixMaxEuros]   ex : chercher 2027-02-10 2027-02-13 2");
        System.out.println("  consulter <n>            détail de l'offre n du dernier classement");
        System.out.println("  photo <n>                enregistre la photo de l'offre n dans un fichier");
        System.out.println("  reserver <n> <nom> <prenom>");
        System.out.println("  rejouer                  renvoie la dernière réservation avec le même id_demande");
        System.out.println("  quitter");
    }

    private void chercher(String[] mots) throws InterruptedException {
        if (mots.length < 4) {
            System.out.println("Usage : chercher <arrivee> <depart> <personnes> [prixMaxEuros]");
            return;
        }
        Sejour sejour = new Sejour(mots[1], mots[2], Integer.parseInt(mots[3]));
        Long prixMax = null;
        if (mots.length > 4) {
            prixMax = Long.parseLong(mots[4]) * 100; // euros -> centimes
        }
        System.out.println("Recherche " + sejour.arrivee() + " -> " + sejour.depart() + ", "
                + sejour.personnes() + " personne(s)...");
        long debut = System.currentTimeMillis();

        // On lance la recherche, puis on lit les résultats un par un et on les affiche dès qu'ils arrivent.
        Recherche recherche = comparateur.lancerRecherche(sejour, prixMax);
        while (!recherche.terminee()) {
            ResultatSource resultat = recherche.attendreSuivant(100);
            if (resultat != null) {
                afficherResultat(resultat, System.currentTimeMillis() - debut);
            }
        }

        Classement classement = recherche.classement();
        dernierSejour = sejour;
        dernieresOffres = classement.offres();
        afficherClassement(classement);
        System.out.println("Terminé en " + (System.currentTimeMillis() - debut) + " ms.");
    }

    /** Une ligne par résultat qui arrive : les offres d'un hôtel, ou l'échec d'un hôtel ou d'une agence. */
    private void afficherResultat(ResultatSource r, long tempsMs) {
        if (r.aEchoue()) {
            System.out.printf("  [%5d ms] %s : ECHEC %s%n", tempsMs, nomSource(r.agenceId(), r.hotelId()),
                    r.echec().cause());
            return;
        }
        System.out.printf("  [%5d ms] %s / %s : %d offre(s)%n", tempsMs, r.agenceId(), r.hotelId(), r.offres().size());
        for (Offre o : r.offres()) {
            System.out.printf("             %s  %s  %s%n", euros(o.prixSejourCentimes()), o.idOffre(), o.typeChambre());
        }
    }

    private void afficherClassement(Classement classement) {
        System.out.println("Classement final par prix :");
        if (classement.offres().isEmpty()) {
            System.out.println("  (aucune offre)");
        }
        int numero = 1;
        for (Offre o : classement.offres()) {
            System.out.printf("  %2d. %s  %-8s %-10s %-9s %d lit(s)  (%s)%n", numero, euros(o.prixSejourCentimes()),
                    o.agenceId(), o.idOffre(), o.typeChambre(), o.lits(), o.hotelNom());
            numero++;
        }
        if (!classement.echecs().isEmpty()) {
            System.out.println("N'ont pas répondu :");
            for (EchecSource e : classement.echecs()) {
                System.out.println("  " + nomSource(e.agenceId(), e.hotelId()) + " : " + e.cause() + " - " + e.detail());
            }
        }
    }

    /** « agence agence-b » (agence entière) ou « hôtel hotel3 (via agence-a) » (un hôtel d'une agence). */
    private String nomSource(String agenceId, String hotelId) {
        if (hotelId == null) {
            return "agence " + agenceId;
        }
        return "hôtel " + hotelId + " (via " + agenceId + ")";
    }

    private void consulter(String[] mots) throws ErreurAgence {
        Offre offre = choisir(mots);
        if (offre == null) {
            return;
        }
        DetailOffre d = comparateur.consulter(offre, dernierSejour);
        System.out.println("  " + d.offre().hotelNom() + " (" + d.etoiles() + " étoiles), " + d.ville());
        System.out.println("  chambre " + d.offre().typeChambre() + ", " + d.offre().lits() + " lit(s), "
                + euros(d.offre().prixSejourCentimes()) + " via " + d.offre().agenceId());
    }

    private void photo(String[] mots) throws ErreurAgence {
        Offre offre = choisir(mots);
        if (offre == null) {
            return;
        }
        PhotoOffre p = comparateur.photo(offre);
        String extension = ".jpg";
        if (p.typeMedia().endsWith("png")) {
            extension = ".png";
        }
        Path fichier = Path.of("photo-" + offre.idOffre().replace('/', '_') + extension);
        try {
            Files.write(fichier, p.contenu());
            System.out.println("  Photo enregistrée : " + fichier.toAbsolutePath() + " (" + p.contenu().length
                    + " octets, " + p.typeMedia() + ")");
            ouvrir(fichier);
        } catch (IOException e) {
            System.out.println("  Impossible d'écrire le fichier : " + e.getMessage());
        }
    }

    private void reserver(String[] mots) throws ErreurAgence {
        if (mots.length < 4) {
            System.out.println("Usage : reserver <n> <nom> <prenom>");
            return;
        }
        Offre offre = choisir(mots);
        if (offre == null) {
            return;
        }
        // La clé de rejeu est créée ICI, une fois par demande, et réutilisée par « rejouer ».
        dernierIdDemande = "cmp-" + UUID.randomUUID();
        dernierOffreReservee = offre;
        dernierNom = mots[2];
        dernierPrenom = mots[3];
        envoyerReservation();
    }

    private void rejouer() throws ErreurAgence {
        if (dernierIdDemande == null) {
            System.out.println("Aucune réservation à rejouer.");
            return;
        }
        System.out.println("  Rejeu avec le même id_demande : " + dernierIdDemande);
        envoyerReservation();
    }

    private void envoyerReservation() throws ErreurAgence {
        Reservation r = comparateur.reserver(dernierIdDemande, dernierOffreReservee, dernierSejour,
                dernierNom, dernierPrenom);
        System.out.println("  Réservation confirmée. Référence : " + r.reference() + ", " + euros(r.prixSejourCentimes())
                + " (id_demande " + dernierIdDemande + ")");
    }

    /** « 3 » devient l'offre n°3 du dernier classement ; null avec un message si le numéro n'est pas bon. */
    private Offre choisir(String[] mots) {
        if (dernierSejour == null || dernieresOffres.isEmpty()) {
            System.out.println("Faites d'abord une recherche avec « chercher ».");
            return null;
        }
        if (mots.length < 2) {
            System.out.println("Donnez le numéro de l'offre.");
            return null;
        }
        int n = Integer.parseInt(mots[1]);
        if (n < 1 || n > dernieresOffres.size()) {
            System.out.println("Numéro inconnu : le classement va de 1 à " + dernieresOffres.size() + ".");
            return null;
        }
        return dernieresOffres.get(n - 1);
    }

    /** Sur macOS, ouvre le fichier ; sur un autre système l'ouverture est simplement ignorée. */
    private void ouvrir(Path fichier) {
        try {
            new ProcessBuilder("open", fichier.toString()).start();
        } catch (IOException e) {
            // pas de commande « open » : le fichier est déjà enregistré, c'est suffisant
        }
    }

    /** Sur le réseau le prix est en centimes (entier) ; on ne le met en euros que pour l'affichage. */
    static String euros(long centimes) {
        return String.format("%d,%02d EUR", centimes / 100, centimes % 100);
    }
}
