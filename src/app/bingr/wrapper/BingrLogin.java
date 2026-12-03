package app.bingr.wrapper;

import java.net.URI;

final class BingrLogin {
    private BingrLogin() {}

    static boolean isBingr(URI origin) {
        return DomainResolver.PRIMARY.equals(origin) || DomainResolver.FALLBACK.equals(origin);
    }

    static boolean authenticationPage(String url) {
        if (DomainResolver.httpsOrigin(url) == null) return false;
        String path = URI.create(url).getPath();
        return path.equals("/login") || path.equals("/login/") || path.startsWith("/auth/");
    }

    static boolean providerStart(URI active, String currentUrl, String targetUrl) {
        URI destination = DomainResolver.httpsOrigin(targetUrl);
        if (!isBingr(active) || !active.equals(DomainResolver.httpsOrigin(currentUrl))
                || !authenticationPage(currentUrl) || destination == null
                || !destination.getHost().equals("api." + active.getHost())) return false;
        String path = URI.create(targetUrl).getPath();
        return path.equals("/api/auth/google") || path.equals("/api/auth/github");
    }

    static boolean mirrorLogin(URI active, String currentUrl, String targetUrl) {
        URI destination = DomainResolver.httpsOrigin(targetUrl);
        return isBingr(active) && isBingr(destination)
                && isBingr(DomainResolver.httpsOrigin(currentUrl))
                && (authenticationPage(currentUrl) || authenticationPage(targetUrl));
    }

    static boolean approvalLink(URI origin, String url) {
        URI target = DomainResolver.httpsOrigin(url);
        if (!isBingr(origin) || !origin.equals(target)) return false;
        URI parsed = URI.create(url);
        return "/auth/pair".equals(parsed.getPath()) && parsed.getRawQuery() != null
                && parsed.getRawQuery().matches("code=[A-Za-z0-9_%.-]{6,256}")
                && parsed.getFragment() == null;
    }
}
