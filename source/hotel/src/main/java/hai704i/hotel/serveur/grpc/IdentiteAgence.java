package hai704i.hotel.serveur.grpc;

import java.util.Optional;

import fr.umontpellier.hai704i.hotel.v1.HotelGrpc;
import hai704i.hotel.serveur.configuration.Agences;
import hai704i.hotel.serveur.domaine.Agence;
import io.grpc.Context;
import io.grpc.Contexts;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import org.springframework.grpc.server.GlobalServerInterceptor;
import org.springframework.stereotype.Component;

/**
 * Qui appelle ? L'agence s'identifie dans les MÉTADONNÉES (agence-id, agence-secret),
 * pas dans les messages. Ce contrôle est le même pour toutes les méthodes : il est donc
 * fait une seule fois, ici, avant le service.
 *
 * <p>Absente ou secret faux : UNAUTHENTICATED. Sinon l'agence est posée dans le
 * contexte de l'appel, d'où le service la relit.
 * Seules les méthodes du service Hotel sont contrôlées : la réflexion reste ouverte
 * pour que Postman puisse découvrir le contrat.
 */
@Component
@GlobalServerInterceptor
public class IdentiteAgence implements ServerInterceptor {

    /** L'agence authentifiée de l'appel en cours. */
    public static final Context.Key<Agence> AGENCE = Context.key("agence");

    static final Metadata.Key<String> ID =
            Metadata.Key.of("agence-id", Metadata.ASCII_STRING_MARSHALLER);
    static final Metadata.Key<String> SECRET =
            Metadata.Key.of("agence-secret", Metadata.ASCII_STRING_MARSHALLER);

    private final Agences agences;

    IdentiteAgence(Agences agences) {
        this.agences = agences;
    }

    @Override
    public <Q, R> ServerCall.Listener<Q> interceptCall(ServerCall<Q, R> appel, Metadata entetes,
                                                       ServerCallHandler<Q, R> suite) {
        String methode = appel.getMethodDescriptor().getFullMethodName();
        if (!methode.startsWith(HotelGrpc.SERVICE_NAME + "/")) {
            return suite.startCall(appel, entetes);   // réflexion, santé : pas de contrôle
        }
        String id = entetes.get(ID);
        String secret = entetes.get(SECRET);
        Optional<Agence> agence = id == null ? Optional.empty() : agences.parId(id);
        if (agence.isEmpty() || secret == null || !agence.get().secret().equals(secret)) {
            appel.close(Status.UNAUTHENTICATED.withDescription("agence inconnue ou secret invalide"),
                    new Metadata());
            return new ServerCall.Listener<Q>() { };
        }
        Context contexte = Context.current().withValue(AGENCE, agence.get());
        return Contexts.interceptCall(contexte, appel, entetes, suite);
    }
}
