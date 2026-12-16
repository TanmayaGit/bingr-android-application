package app.bingr.wrapper;

public class AdFilterCheck {
    private static void check(String host, String path, boolean main, boolean expected) {
        if (AdFilter.blocks(host, path, main) != expected) throw new AssertionError(host + path);
    }

    public static void main(String[] args) {
        check("A.DoubleClick.NET.", "/", true, true);
        check("ads.example.org", "/script.js", false, true);
        check("hdplay4u.tv", "/ads/banner.js", false, true);
        check("cdn.example.org", "/js/popunder.min.js", false, true);
        check("hdplay4u.tv", "/vast.xml", false, true);
        check("hdplay4u.tv", "/ads/movie", true, false);
        check("notdoubleclick.net", "/downloads/movie.m3u8", false, false);
        check("cdn.example.org", "/stream/segment.ts", false, false);
        check("hdplay4u.tv", "/", true, false);
        check("accounts.google.com", "/login", true, false);
        check(null, null, false, false);
        System.out.println("Passed ad filter and playback URL checks.");
    }
}
