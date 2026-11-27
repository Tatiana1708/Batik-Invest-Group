package cm.batikinvest.group.domain.enums;

public enum RequestType {
    SERVICE("SRV"),
    VEHICULE_VENTE("VTE"),
    VEHICULE_LOCATION("LOC"),
    PARTENARIAT("GEN"),
    AUTRE("GEN");

    private final String referencePrefix;

    RequestType(String referencePrefix) {
        this.referencePrefix = referencePrefix;
    }

    public String referencePrefix() {
        return referencePrefix;
    }
}
