package cm.batikinvest.group.domain.enums;

public enum SaleOfferStatus {
    BROUILLON,
    A_VALIDER,
    DISPONIBLE,
    RESERVE,
    VENDU,
    RETIRE,
    ARCHIVE;

    /** Une annonce ne peut etre publiee comme disponible que dans cet etat. */
    public boolean isPubliclyAvailable() {
        return this == DISPONIBLE;
    }
}
