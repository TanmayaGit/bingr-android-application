package app.bingr.wrapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.net.ssl.HttpsURLConnection;

final class DomainResolver {
    static final URI PRIMARY = URI.create("https://bingr.st");
    static final URI FALLBACK = URI.create("https://bingr.one");
    static final URI DIRECTORY = URI.create("https://bingr.fans");

    private static final Pattern HREF = Pattern.compile(
            "<a\\b[^>]*?\\bhref\\s*=\\s*(['\"])(https://[^'\"<>\\s]+)\\1",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TITLE = Pattern.compile(
            "<title[^>]*>\\s*Bingr(?:\\s|<|&|[—–|:-])",
            Pattern.CASE_INSENSITIVE);

    interface Fetcher {
        Response fetch(URI url, int limit) throws IOException;
    }

    static final class Response {
        final int status;
        final String location;
        final String html;

        Response(int status, String location, String html) {
            this.status = status;
            this.location = location;
            this.html = html;
        }
    }

    private final Fetcher fetcher;

    DomainResolver(Fetcher fetcher) {
        this.fetcher = fetcher;
    }

    static URI httpsOrigin(String value) {
        try {
            URI uri = URI.create(value);
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null
                    || uri.getUserInfo() != null || (uri.getPort() != -1 && uri.getPort() != 443)
                    || !host.matches("(?i)[a-z0-9.-]+\\.[a-z][a-z0-9-]*")
                    || host.endsWith(".localhost") || host.endsWith(".local")) return null;
            return URI.create("https://" + host.toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException invalid) {
            return null;
        }
    }

    List<URI> directoryEntries() {
        try {
            URI page = DIRECTORY.resolve("/");
            Response response = fetcher.fetch(page, 192 * 1024);
            for (int i = 0; i < 3 && response.status >= 300 && response.status < 400; i++) {
                URI next = redirect(page, response);
                URI origin = next == null ? null : httpsOrigin(next.toString());
                if (!DIRECTORY.equals(origin) && !URI.create("https://www.bingr.fans").equals(origin)) {
                    return new ArrayList<>();
                }
                page = next;
                response = fetcher.fetch(page, 192 * 1024);
            }
            Set<URI> origins = new LinkedHashSet<>();
            if (response.status == 200) {
                Matcher links = HREF.matcher(response.html);
                while (links.find() && origins.size() < 8) {
                    URI origin = httpsOrigin(links.group(2));
                    if (origin == null) continue;
                    String path = URI.create(links.group(2)).getPath();
                    if (!origin.getHost().endsWith("bingr.fans")
                            && (path.isEmpty() || "/".equals(path) || "/home".equals(path)
                            || "/home/".equals(path))) origins.add(origin);
                }
            }
            return new ArrayList<>(origins);
        } catch (IOException | IllegalArgumentException unavailable) {
            return new ArrayList<>();
        }
    }

    URI choose(URI last, List<URI> listed, URI skip) {
        Set<URI> candidates = new LinkedHashSet<>();
        // Website sessions are scoped to their domain. Switch only if it stops working.
        if (last != null) candidates.add(last);
        candidates.addAll(listed);
        candidates.add(PRIMARY);
        candidates.add(FALLBACK);
        for (URI candidate : candidates) {
            if (candidate.equals(skip)) continue;
            URI available = probe(candidate);
            if (available != null && !httpsOrigin(available.toString()).equals(skip)) return available;
        }
        return null;
    }

    private URI probe(URI origin) {
        URI page = origin.resolve("/home");
        try {
            for (int i = 0; i < 5; i++) {
                Response response = fetcher.fetch(page, 96 * 1024);
                if (response.status == 200) {
                    return TITLE.matcher(response.html).find() ? page : null;
                }
                URI next = redirect(page, response);
                if (next == null) return null;
                boolean sameOrigin = httpsOrigin(page.toString()).equals(httpsOrigin(next.toString()));
                if (!sameOrigin && response.status != 301 && response.status != 308) return null;
                page = next;
            }
        } catch (IOException unavailable) {
            return null;
        }
        return null;
    }

    private static URI redirect(URI page, Response response) {
        if (response.status < 300 || response.status >= 400 || response.location == null) return null;
        try {
            URI target = page.resolve(response.location);
            String path = target.getPath();
            if (httpsOrigin(target.toString()) == null || !("/".equals(path) || "/home".equals(path)
                    || "/home/".equals(path) || path.isEmpty())) return null;
            return target;
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    static Response download(URI url, int limit) throws IOException {
        HttpsURLConnection connection = (HttpsURLConnection) url.toURL().openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(3600);
        connection.setReadTimeout(3600);
        connection.setUseCaches(false);
        connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36");
        connection.setRequestProperty("Accept", "text/html,application/xhtml+xml");
        try {
            int status = connection.getResponseCode();
            String location = connection.getHeaderField("Location");
            if (status != 200) return new Response(status, location, "");
            try (InputStream stream = connection.getInputStream()) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                byte[] chunk = new byte[4096];
                while (bytes.size() < limit) {
                    int read = stream.read(chunk, 0, Math.min(chunk.length, limit - bytes.size()));
                    if (read < 0) break;
                    bytes.write(chunk, 0, read);
                    if (limit == 96 * 1024 && bytes.size() >= 8192
                            && TITLE.matcher(new String(bytes.toByteArray(), StandardCharsets.UTF_8)).find()) {
                        break;
                    }
                }
                return new Response(status, location, new String(bytes.toByteArray(), StandardCharsets.UTF_8));
            }
        } finally {
            connection.disconnect();
        }
    }
}
