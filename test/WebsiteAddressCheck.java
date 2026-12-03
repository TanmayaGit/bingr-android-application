package app.bingr.wrapper;

import java.net.URI;
import java.util.Objects;

public final class WebsiteAddressCheck {
    private static void address(String raw, String expected) {
        URI actual = WebsiteAddress.parse(raw);
        URI value = expected == null ? null : URI.create(expected);
        if (!Objects.equals(value, actual)) throw new AssertionError(raw + ": " + actual);
        if (actual != null && !actual.equals(WebsiteAddress.parse(actual.toString()))) {
            throw new AssertionError("Saved address did not round trip: " + actual);
        }
    }

    public static void main(String[] args) {
        address("  example.com  ", "https://example.com/");
        address("example.com/home", "https://example.com/home");
        address("HTTPS://Example.COM:443/home?q=a%20b#latest", "https://example.com/home?q=a%20b#latest");
        address("https://example.com?next=https://example.org/a", "https://example.com/?next=https://example.org/a");
        address("https://example.com//path", "https://example.com//path");
        address("http://example.com", null);
        address("https://example.com@other.com/", null);
        address("https://example.com\\@other.com/", null);
        address("//example.com/", null);
        address("javascript:alert(1)", null);
        address("not a host", null);
        address("", null);
        System.out.println("Passed custom address validation and saved-address round trips.");
    }
}
