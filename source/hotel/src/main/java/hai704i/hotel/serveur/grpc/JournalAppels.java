package hai704i.hotel.serveur.grpc;

import io.grpc.ForwardingServerCall.SimpleForwardingServerCall;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.grpc.server.GlobalServerInterceptor;
import org.springframework.stereotype.Component;

/**
 * Un intercepteur serveur qui journalise chaque appel : la méthode, l'identifiant
 * de corrélation transmis en métadonnée (x-correlation-id) et le statut final.
 * Il ne journalise jamais le secret de l'agence.
 */
@Component
@GlobalServerInterceptor
public class JournalAppels implements ServerInterceptor {

    private static final Logger JOURNAL = LoggerFactory.getLogger(JournalAppels.class);

    static final Metadata.Key<String> CORRELATION =
            Metadata.Key.of("x-correlation-id", Metadata.ASCII_STRING_MARSHALLER);

    @Override
    public <Q, R> ServerCall.Listener<Q> interceptCall(ServerCall<Q, R> appel, Metadata entetes,
                                                       ServerCallHandler<Q, R> suite) {
        String methode = appel.getMethodDescriptor().getFullMethodName();
        String correlation = entetes.get(CORRELATION);
        JOURNAL.info("-> {} correlation={}", methode, correlation == null ? "-" : correlation);

        ServerCall<Q, R> observe = new SimpleForwardingServerCall<>(appel) {
            @Override
            public void close(Status statut, Metadata fin) {
                JOURNAL.info("<- {} {}", methode, statut.getCode());
                super.close(statut, fin);
            }
        };
        return suite.startCall(observe, entetes);
    }
}
