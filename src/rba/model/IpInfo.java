package rba.model;

/** Información de inteligencia sobre una IP (simulada). */
public record IpInfo(String ip, GeoLocation location, NetworkType networkType, String isp) {
    public String summary() {
        return location.display() + "  ·  " + networkType.getLabel() + "  ·  " + isp;
    }
}
