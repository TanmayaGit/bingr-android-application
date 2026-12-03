package app.bingr.wrapper;

import java.net.URI;
import java.util.Locale;

final class WebsiteAddress {
    private WebsiteAddress() {}

    static URI parse(String input) {
        String address = input.trim();
        if (address.isEmpty() || address.startsWith("/") || address.indexOf('\\') >= 0) return null;

        if (!address.toLowerCase(Locale.ROOT).startsWith("https://")) {
            if (address.contains("://")) return null;
            address = "https://" + address;
        }

        URI origin = DomainResolver.httpsOrigin(address);
        if (origin == null) return null;

        URI url = URI.create(address);
        String suffix = url.getRawPath();
        if (suffix.isEmpty()) suffix = "/";
        if (url.getRawQuery() != null) suffix += "?" + url.getRawQuery();
        if (url.getRawFragment() != null) suffix += "#" + url.getRawFragment();
        return URI.create(origin.toString() + suffix);
    }
}
