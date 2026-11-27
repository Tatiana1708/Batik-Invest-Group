package cm.batikinvest.group.service;

import cm.batikinvest.group.common.ApiException;
import cm.batikinvest.group.domain.enums.RequestStatus;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Transitions autorisees du pipeline prospect. Toute autre transition est refusee. */
public final class RequestWorkflow {

    private static final Map<RequestStatus, Set<RequestStatus>> ALLOWED = new EnumMap<>(RequestStatus.class);

    static {
        ALLOWED.put(RequestStatus.NOUVELLE, EnumSet.of(
                RequestStatus.A_QUALIFIER, RequestStatus.EN_COURS, RequestStatus.REFUSEE_PERDUE));
        ALLOWED.put(RequestStatus.A_QUALIFIER, EnumSet.of(
                RequestStatus.EN_COURS, RequestStatus.EN_ATTENTE_CLIENT, RequestStatus.REFUSEE_PERDUE));
        ALLOWED.put(RequestStatus.EN_COURS, EnumSet.of(
                RequestStatus.EN_ATTENTE_CLIENT, RequestStatus.DEVIS_TRANSMIS,
                RequestStatus.ACCEPTEE, RequestStatus.REFUSEE_PERDUE));
        ALLOWED.put(RequestStatus.EN_ATTENTE_CLIENT, EnumSet.of(
                RequestStatus.EN_COURS, RequestStatus.DEVIS_TRANSMIS, RequestStatus.REFUSEE_PERDUE));
        ALLOWED.put(RequestStatus.DEVIS_TRANSMIS, EnumSet.of(
                RequestStatus.ACCEPTEE, RequestStatus.EN_COURS, RequestStatus.REFUSEE_PERDUE));
        ALLOWED.put(RequestStatus.ACCEPTEE, EnumSet.of(
                RequestStatus.EN_COURS, RequestStatus.TERMINEE_CLOTUREE));
        ALLOWED.put(RequestStatus.REFUSEE_PERDUE, EnumSet.of(RequestStatus.EN_COURS));
        ALLOWED.put(RequestStatus.TERMINEE_CLOTUREE, EnumSet.noneOf(RequestStatus.class));
    }

    private RequestWorkflow() {
    }

    public static void assertTransition(RequestStatus from, RequestStatus to) {
        if (from == to) {
            throw ApiException.badRequest("STATUS_UNCHANGED", "La demande est deja dans ce statut.");
        }
        if (!ALLOWED.getOrDefault(from, Set.of()).contains(to)) {
            throw ApiException.conflict("INVALID_TRANSITION",
                    "Transition de statut non autorisee : " + from + " vers " + to + ".", null);
        }
    }

    public static Set<RequestStatus> nextStatuses(RequestStatus from) {
        return ALLOWED.getOrDefault(from, Set.of());
    }
}
