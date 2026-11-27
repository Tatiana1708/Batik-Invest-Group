package cm.batikinvest.group.domain.enums;

public enum VehicleStatus {
    DISPONIBLE,
    RESERVE,
    VENDU,
    RETIRE,
    MAINTENANCE,
    ARCHIVE;

    public boolean isPublishableForSale() {
        return this == DISPONIBLE;
    }

    public boolean isRentable() {
        return this == DISPONIBLE || this == RESERVE;
    }
}
