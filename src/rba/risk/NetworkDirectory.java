package rba.risk;

import rba.model.GeoLocation;
import rba.model.IpInfo;
import rba.model.NetworkType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Directorio simulado de inteligencia de IPs (equivalente a una base GeoIP).
 * Usa un {@link LinkedHashMap} IP → información.
 */
public final class NetworkDirectory {

    private static final Pattern IPV4 = Pattern.compile(
            "^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$");

    private static final GeoLocation LIMA = new GeoLocation("Lima", "Perú", "PE", -12.0464, -77.0428);

    private static final Map<String, IpInfo> DIRECTORY = new LinkedHashMap<>();

    static {
        add("190.12.45.10", LIMA, NetworkType.RESIDENTIAL, "Movistar Perú (hogar)");
        add("179.6.22.140", LIMA, NetworkType.MOBILE, "Claro Perú 4G");
        add("10.20.0.15", LIMA, NetworkType.CORPORATE, "Red interna corporativa");
        add("181.65.200.3", new GeoLocation("Arequipa", "Perú", "PE", -16.4090, -71.5375), NetworkType.RESIDENTIAL, "Entel Perú");
        add("200.48.11.7", new GeoLocation("Buenos Aires", "Argentina", "AR", -34.6037, -58.3816), NetworkType.RESIDENTIAL, "Telecom Argentina");
        add("152.231.8.44", new GeoLocation("Santiago", "Chile", "CL", -33.4489, -70.6693), NetworkType.RESIDENTIAL, "VTR Chile");
        add("189.203.45.12", new GeoLocation("Ciudad de México", "México", "MX", 19.4326, -99.1332), NetworkType.RESIDENTIAL, "Telmex");
        add("88.27.14.201", new GeoLocation("Madrid", "España", "ES", 40.4168, -3.7038), NetworkType.RESIDENTIAL, "Telefónica España");
        add("81.2.69.160", new GeoLocation("Londres", "Reino Unido", "GB", 51.5072, -0.1276), NetworkType.RESIDENTIAL, "BT Group");
        add("104.244.72.115", new GeoLocation("Ashburn", "Estados Unidos", "US", 39.0438, -77.4874), NetworkType.DATACENTER, "Amazon AWS");
        add("103.21.244.9", new GeoLocation("Pekín", "China", "CN", 39.9042, 116.4074), NetworkType.DATACENTER, "Alibaba Cloud");
        add("91.214.124.20", new GeoLocation("Moscú", "Rusia", "RU", 55.7558, 37.6173), NetworkType.VPN, "Proxy anónimo");
        add("185.220.101.4", new GeoLocation("Frankfurt", "Alemania", "DE", 50.1109, 8.6821), NetworkType.TOR, "Tor exit relay");
    }

    private NetworkDirectory() { }

    private static void add(String ip, GeoLocation loc, NetworkType type, String isp) {
        DIRECTORY.put(ip, new IpInfo(ip, loc, type, isp));
    }

    public static boolean isValidIpv4(String ip) {
        return ip != null && IPV4.matcher(ip.trim()).matches();
    }

    /** Resuelve una IP. Si no está en el directorio se clasifica heurísticamente. */
    public static IpInfo lookup(String rawIp) {
        String ip = rawIp == null ? "" : rawIp.trim();
        IpInfo known = DIRECTORY.get(ip);
        if (known != null) return known;
        if (ip.startsWith("10.") || ip.startsWith("192.168.") || ip.matches("^172\\.(1[6-9]|2\\d|3[01])\\..*")) {
            return new IpInfo(ip, LIMA, NetworkType.CORPORATE, "Red privada (RFC 1918)");
        }
        if (ip.startsWith("127.")) {
            return new IpInfo(ip, LIMA, NetworkType.CORPORATE, "Loopback local");
        }
        return new IpInfo(ip, GeoLocation.UNKNOWN, NetworkType.UNKNOWN, "ISP desconocido");
    }

    public static List<IpInfo> presets() {
        return new ArrayList<>(DIRECTORY.values());
    }

    public static String homeIp() { return "190.12.45.10"; }
}
