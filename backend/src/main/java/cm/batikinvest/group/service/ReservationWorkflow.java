package cm.batikinvest.group.service;

import cm.batikinvest.group.common.ApiException;
import cm.batikinvest.group.domain.enums.ReservationStatus;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Transitions autorisees du cycle de location. */
public final class ReservationWorkflow {

    private static final Map<ReservationStatus, Set<ReservationStatus>> ALLOWED = new EnumMap<>(ReservationStatus.class);

    static {
        ALLOWED.put(ReservationStatus.DEMANDE_RECUE, EnumSet.of(
                ReservationStatus.A_COMPLETER, ReservationStatus.PROPOSITION_ENVOYEE,
                ReservationStatus.OPTION_TEMPORAIRE, ReservationStatus.CONFIRMEE,
                ReservationStatus.REFUSEE, ReservationStatus.ANNULEE));
        ALLOWED.put(ReservationStatus.A_COMPLETER, EnumSet.of(
                ReservationStatus.PROPOSITION_ENVOYEE, ReservationStatus.CONFIRMEE,
                ReservationStatus.REFUSEE, ReservationStatus.ANNULEE));
        ALLOWED.put(ReservationStatus.PROPOSITION_ENVOYEE, EnumSet.of(
                ReservationStatus.OPTION_TEMPORAIRE, ReservationStatus.CONFIRMEE,
                ReservationStatus.REFUSEE, ReservationStatus.ANNULEE));
        ALLOWED.put(ReservationStatus.OPTION_TEMPORAIRE, EnumSet.of(
                ReservationStatus.CONFIRMEE, ReservationStatus.REFUSEE, ReservationStatus.ANNULEE));
        ALLOWED.put(ReservationStatus.CONFIRMEE, EnumSet.of(
                ReservationStatus.EN_COURS, ReservationStatus.ANNULEE,
                ReservationStatus.NON_PRESENTATION, ReservationStatus.TERMINEE));
        ALLOWED.put(ReservationStatus.EN_COURS, EnumSet.of(
                ReservationStatus.RETOURNEE, ReservationStatus.TERMINEE));
        ALLOWED.put(ReservationStatus.RETOURNEE, EnumSet.of(ReservationStatus.TERMINEE));
        ALLOWED.put(ReservationStatus.TERMINEE, EnumSet.noneOf(ReservationStatus.class));
        ALLOWED.put(ReservationStatus.ANNULEE, EnumSet.noneOf(ReservationStatus.class));
        ALLOWED.put(ReservationStatus.REFUSEE, EnumSet.noneOf(ReservationStatus.class));
        ALLOWED.put(ReservationStatus.NON_PRESENTATION, EnumSet.noneOf(ReservationStatus.class));
    }

    private ReservationWorkflow() {
    }

    public static void assertTransition(ReservationStatus from, ReservationStatus to) {
        if (from == to) {
            throw ApiException.badRequest("STATUS_UNCHANGED", "La reservation est deja dans ce statut.");
        }
        if (!ALLOWED.getOrDefault(from, Set.of()).contains(to)) {
            throw ApiException.conflict("INVALID_TRANSITION",
                    "Transition non autorisee : " + from + " vers " + to + ".", null);
        }
    }
}
