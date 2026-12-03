package rba.model;

/** Tipo de red desde la que se origina la conexión, con su riesgo base. */
public enum NetworkType {
    RESIDENTIAL("Residencial", 0),
    MOBILE("Red móvil", 0),
    CORPORATE("Red corporativa", 0),
    VPN("VPN / Proxy anónimo", 15),
    DATACENTER("Hosting / Datacenter", 15),
    TOR("Nodo de salida Tor", 25),
    UNKNOWN("Desconocida", 5);

    private final String label;
    private final int baseRisk;
    NetworkType(String label, int baseRisk) { this.label = label; this.baseRisk = baseRisk; }
    public String getLabel() { return label; }
    public int getBaseRisk() { return baseRisk; }
    @Override public String toString() { return label; }
}
