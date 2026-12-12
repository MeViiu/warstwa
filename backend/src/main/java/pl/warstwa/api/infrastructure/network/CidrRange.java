package pl.warstwa.api.infrastructure.network;

/** Zakres adresów IPv4 w zapisie CIDR, np. 192.168.30.0/24. */
public final class CidrRange {

    private static final int IPV4_BITS = 32;

    private final int network;
    private final int mask;

    private CidrRange(int network, int mask) {
        this.network = network;
        this.mask = mask;
    }

    public static CidrRange parse(String cidr) {
        String[] parts = cidr.trim().split("/");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Oczekiwano zapisu CIDR, np. 192.168.30.0/24");
        }
        int prefix = Integer.parseInt(parts[1]);
        if (prefix < 0 || prefix > IPV4_BITS) {
            throw new IllegalArgumentException("Prefiks musi być w zakresie 0–32");
        }
        int mask = prefix == 0 ? 0 : -1 << (IPV4_BITS - prefix);
        return new CidrRange(parseIpv4(parts[0]) & mask, mask);
    }

    /** Zwraca false dla wszystkiego, co nie jest poprawnym adresem IPv4, także dla nazw hostów. */
    public boolean contains(String address) {
        if (address == null) {
            return false;
        }
        try {
            return (parseIpv4(address) & mask) == network;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static int parseIpv4(String address) {
        String[] octets = address.trim().split("\\.", -1);
        if (octets.length != 4) {
            throw new IllegalArgumentException("Niepoprawny adres IPv4: " + address);
        }
        int result = 0;
        for (String octet : octets) {
            if (octet.isEmpty() || octet.length() > 3 || !octet.chars().allMatch(Character::isDigit)) {
                throw new IllegalArgumentException("Niepoprawny adres IPv4: " + address);
            }
            int value = Integer.parseInt(octet);
            if (value > 255) {
                throw new IllegalArgumentException("Niepoprawny adres IPv4: " + address);
            }
            result = (result << 8) | value;
        }
        return result;
    }
}
