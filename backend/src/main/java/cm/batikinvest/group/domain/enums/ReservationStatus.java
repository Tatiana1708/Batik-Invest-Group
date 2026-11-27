package cm.batikinvest.group.domain.enums;

public enum ReservationStatus {
    DEMANDE_RECUE,
    A_COMPLETER,
    PROPOSITION_ENVOYEE,
    OPTION_TEMPORAIRE,
    CONFIRMEE,
    EN_COURS,
    RETOURNEE,
    TERMINEE,
    ANNULEE,
    REFUSEE,
    NON_PRESENTATION;

    /** Etats qui bloquent la periode du vehicule. */
    public boolean blocksCalendar() {
        return this == CONFIRMEE || this == EN_COURS || this == RETOURNEE;
    }

    public boolean isTerminal() {
        return this == TERMINEE || this == ANNULEE || this == REFUSEE || this == NON_PRESENTATION;
    }
}
