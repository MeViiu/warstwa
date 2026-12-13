package pl.warstwa.api.infrastructure.printer.bambu;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.security.GeneralSecurityException;
import java.security.cert.X509Certificate;

/**
 * Drukarki Bambu w trybie LAN używają certyfikatu podpisanego przez własne CA producenta,
 * którego nie ma w systemowym magazynie zaufania. Dlatego połączenie szyfrujemy, ale certyfikatu
 * nie weryfikujemy. Ryzyko ograniczamy tym, że łączymy się wyłącznie z adresami z sieci drukarek
 * (patrz {@code warstwa.printers.allowed-subnet}).
 */
final class LanTls {

    private LanTls() {
    }

    static SSLSocketFactory printerSocketFactory() {
        try {
            SSLContext context = SSLContext.getInstance("TLSv1.2");
            context.init(null, new TrustManager[]{new AcceptPrinterCertificate()}, null);
            return context.getSocketFactory();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Nie udało się przygotować połączenia TLS z drukarką", e);
        }
    }

    private static final class AcceptPrinterCertificate implements X509TrustManager {

        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType) {
            // Serwer nie przyjmuje połączeń od drukarek.
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType) {
            // Certyfikat drukarki jest samopodpisany; zaufanie wynika z ograniczenia do sieci drukarek.
        }

        @Override
        public X509Certificate[] getAcceptedIssuers() {
            return new X509Certificate[0];
        }
    }
}
