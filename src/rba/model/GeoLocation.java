package rba.model;

/** Ubicación geográfica simulada asociada a una IP. */
public record GeoLocation(String city, String country, String countryCode, double lat, double lon) {

    public static final GeoLocation UNKNOWN =
            new GeoLocation("Desconocida", "Desconocido", "??", Double.NaN, Double.NaN);

    public boolean isKnown() { return !Double.isNaN(lat); }

    /** Distancia en km usando la fórmula de Haversine. */
    public double distanceKm(GeoLocation other) {
        if (other == null || !isKnown() || !other.isKnown()) return 0;
        double r = 6371.0;
        double dLat = Math.toRadians(other.lat - lat);
        double dLon = Math.toRadians(other.lon - lon);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(other.lat))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * r * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    public String display() {
        return isKnown() ? city + ", " + country : "Ubicación desconocida";
    }

    @Override public String toString() { return display(); }
}
