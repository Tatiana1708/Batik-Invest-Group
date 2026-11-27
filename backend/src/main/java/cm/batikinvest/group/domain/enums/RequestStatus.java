package cm.batikinvest.group.domain.enums;

public enum RequestStatus {
    NOUVELLE,
    A_QUALIFIER,
    EN_COURS,
    EN_ATTENTE_CLIENT,
    DEVIS_TRANSMIS,
    ACCEPTEE,
    REFUSEE_PERDUE,
    TERMINEE_CLOTUREE;

    public boolean isTerminal() {
        return this == REFUSEE_PERDUE || this == TERMINEE_CLOTUREE;
    }

    public boolean isOpen() {
        return !isTerminal();
    }
}
