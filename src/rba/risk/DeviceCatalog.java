package rba.risk;

import java.util.List;
import java.util.Locale;

/** Huellas de dispositivo / agentes de usuario simulados. */
public final class DeviceCatalog {

    public static final String WINDOWS_CHROME = "Windows 11 · Chrome 130";
    public static final String WINDOWS_EDGE = "Windows 11 · Edge 130";
    public static final String ANDROID_APP = "Android 14 · App móvil";
    public static final String IPHONE = "iPhone 15 · Safari iOS 18";
    public static final String MAC_SAFARI = "macOS Sonoma · Safari 18";
    public static final String LINUX_FIREFOX = "Ubuntu 24.04 · Firefox 131";
    public static final String PYTHON_BOT = "python-requests/2.31 (script)";
    public static final String CURL_BOT = "curl/8.4.0 (script)";
    public static final String HEADLESS = "HeadlessChrome/130 (automatizado)";

    public static final List<String> ALL = List.of(WINDOWS_CHROME, WINDOWS_EDGE, ANDROID_APP, IPHONE,
            MAC_SAFARI, LINUX_FIREFOX, PYTHON_BOT, CURL_BOT, HEADLESS);

    private DeviceCatalog() { }

    /** Detecta clientes automatizados por su agente de usuario. */
    public static boolean isAutomated(String device) {
        String d = device.toLowerCase(Locale.ROOT);
        return d.contains("curl") || d.contains("python") || d.contains("headless")
                || d.contains("bot") || d.contains("script") || d.contains("wget");
    }
}
