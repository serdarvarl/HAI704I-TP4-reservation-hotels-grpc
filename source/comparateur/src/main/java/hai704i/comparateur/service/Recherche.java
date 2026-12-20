package hai704i.comparateur.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import hai704i.comparateur.domaine.Classement;
import hai704i.comparateur.domaine.Cause;
import hai704i.comparateur.domaine.EchecSource;
import hai704i.comparateur.domaine.ErreurAgence;
import hai704i.comparateur.domaine.Offre;
import hai704i.comparateur.domaine.PortAgence;
import hai704i.comparateur.domaine.ResultatSource;
import hai704i.comparateur.domaine.Sejour;

/**
 * Une recherche en cours chez toutes les agences.
 *
 * <p>Même idée que côté agence, simplement :
 * <ul>
 *   <li>un fil (Thread) par agence : toutes les agences sont interrogées EN MÊME TEMPS ;</li>
 *   <li>chaque fil dépose les résultats qui arrivent dans une « boîte aux lettres » ;</li>
 *   <li>celui qui a lancé la recherche (la CLI) lit la boîte et affiche au fur et à mesure ;</li>
 *   <li>une agence absente ou trop lente donne UN échec nommé : les autres continuent.</li>
 * </ul>
 */
public class Recherche {

    private final BlockingQueue<ResultatSource> boite = new LinkedBlockingQueue<>();
    private final List<Thread> fils = new ArrayList<>();
    private final List<ResultatSource> recus = new ArrayList<>();

    public Recherche(List<PortAgence> agences, Sejour sejour, Long prixMaxCentimes) {
        for (PortAgence agence : agences) {
            Thread fil = new Thread(() -> interroger(agence, sejour, prixMaxCentimes));
            fils.add(fil);
            fil.start();
        }
    }

    /** Ce que fait chaque fil : interroger une agence. Si elle échoue, on dépose un échec nommé. */
    private void interroger(PortAgence agence, Sejour sejour, Long prixMaxCentimes) {
        try {
            agence.rechercher(sejour, prixMaxCentimes, boite);
        } catch (ErreurAgence e) {
            boite.add(ResultatSource.echec(new EchecSource(agence.id(), null, e.getCauseAgence(), e.getMessage())));
        } catch (RuntimeException e) {
            boite.add(ResultatSource.echec(
                    new EchecSource(agence.id(), null, Cause.INATTENDU, "erreur imprévue : " + e)));
        }
    }

    /** Attend au plus {@code attenteMs} millisecondes le prochain résultat ; rend null s'il n'y en a pas encore. */
    public ResultatSource attendreSuivant(long attenteMs) throws InterruptedException {
        ResultatSource r = boite.poll(attenteMs, TimeUnit.MILLISECONDS);
        if (r != null) {
            recus.add(r);
        }
        return r;
    }

    /** Vrai quand toutes les agences ont fini et que tout ce qu'elles ont envoyé a été lu. */
    public boolean terminee() {
        for (Thread fil : fils) {
            if (fil.isAlive()) {
                return false;
            }
        }
        return boite.isEmpty();
    }

    /** Le résultat final : les offres triées par prix, et la liste nommée de ce qui a échoué. */
    public Classement classement() {
        List<Offre> offres = new ArrayList<>();
        List<EchecSource> echecs = new ArrayList<>();
        for (ResultatSource r : recus) {
            if (r.aEchoue()) {
                echecs.add(r.echec());
            } else {
                offres.addAll(r.offres());
            }
        }
        Collections.sort(offres);
        return new Classement(offres, echecs);
    }
}
