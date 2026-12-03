package app.bingr.wrapper;

import java.io.IOException;
import java.net.URI;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ResolverCheck {
    private static final String HOME = "<!doctype html><title>Bingr — Home</title>";
    private static final URI NEXT = URI.create("https://example.net");

    private final Map<String, DomainResolver.Response> routes = new HashMap<>();
    private final DomainResolver resolver = new DomainResolver((uri, limit) -> {
        DomainResolver.Response match = routes.get(uri.toString());
        if (match == null) throw new IOException("Offline " + uri);
        return match;
    });

    private void route(String url, int status, String location, String html) {
        routes.put(url, new DomainResolver.Response(status, location, html));
    }

    private void check(Object actual, Object expected) {
        if (!java.util.Objects.equals(actual, expected)) {
            throw new AssertionError("Expected " + expected + ", received " + actual);
        }
    }

    private URI choose(URI last, List<URI> listed, URI skip) {
        return resolver.choose(last, listed, skip);
    }

    private void run() {
        route("https://bingr.st/home", 200, null, HOME);
        check(resolver.directoryEntries(), Collections.emptyList());
        check(choose(null, Collections.emptyList(), null), DomainResolver.PRIMARY.resolve("/home"));

        route("https://bingr.one/home", 200, null, HOME);
        route("https://bingr.st/home", 503, null, "");
        check(choose(DomainResolver.PRIMARY, Collections.emptyList(), null),
                DomainResolver.FALLBACK.resolve("/home"));

        route("https://bingr.fans/", 200, null,
                "<a href=\"https://invalid%ZZ.example/\">Malformed</a>"
                + "<a href=\"http://example.org/\">Insecure</a>"
                + "<a href=\"https://example.edu/social/path\">External</a>"
                + "<a class=\"mirror\" href=\"https://example.net/home\">New Bingr domain</a>");
        check(resolver.directoryEntries(), Collections.singletonList(NEXT));
        route("https://example.net/home", 200, null, HOME);
        check(choose(DomainResolver.FALLBACK, resolver.directoryEntries(), null),
                DomainResolver.FALLBACK.resolve("/home"));
        check(choose(DomainResolver.FALLBACK, resolver.directoryEntries(), DomainResolver.FALLBACK),
                NEXT.resolve("/home"));

        route("https://bingr.st/home", 308, "https://example.net/", "");
        route("https://example.net/", 200, null, HOME);
        check(choose(null, Collections.emptyList(), null), NEXT.resolve("/"));
        check(choose(null, Collections.emptyList(), NEXT), DomainResolver.FALLBACK.resolve("/home"));

        route("https://bingr.st/home", 302, "https://example.net/", "");
        check(choose(null, Collections.emptyList(), null), DomainResolver.FALLBACK.resolve("/home"));
        route("https://bingr.st/home", 301, "http://example.net/", "");
        check(choose(null, Collections.emptyList(), null), DomainResolver.FALLBACK.resolve("/home"));
        route("https://example.net/home", 200, null, "<title>Domain for sale</title>");
        check(choose(DomainResolver.FALLBACK, resolver.directoryEntries(), null),
                DomainResolver.FALLBACK.resolve("/home"));
        check(DomainResolver.httpsOrigin("https://fake.example@bingr.st/home"), null);
        check(DomainResolver.httpsOrigin("http://bingr.st/home"), null);
        check(DomainResolver.httpsOrigin("https://127.0.0.1/a"), null);
        check(DomainResolver.httpsOrigin("https://bingr.st:8443/home"), null);
        System.out.println("Passed domain list, redirect, failover, invalid URL, and unavailable directory checks.");
    }

    public static void main(String[] args) {
        new ResolverCheck().run();
    }
}
