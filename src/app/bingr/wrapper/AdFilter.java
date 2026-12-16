package app.bingr.wrapper;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

final class AdFilter {
    private static final Set<String> NETWORKS = new HashSet<>(Arrays.asList(
            "doubleclick.net", "googlesyndication.com", "googleadservices.com",
            "googletagservices.com", "adservice.google.com", "imasdk.googleapis.com",
            "adsystem.com", "amazon-adsystem.com", "adnxs.com", "adsrvr.org",
            "adsterra.com", "adsterra.net", "effectivegatecpm.com", "highperformanceformat.com",
            "profitableratecpm.com", "topcreativeformat.com", "revenuecpmgate.com",
            "profitablecpmrate.com", "effectivecpmgate.com", "highcpmgate.com",
            "popads.net", "popcash.net", "popunder.net", "propellerads.com",
            "onclickads.net", "onclickalgo.com", "onclickperformance.com", "onclkds.com",
            "adexchangeclear.com", "exoclick.com", "exosrv.com", "adf.ly", "juicyads.com",
            "hilltopads.net", "hilltopads.com", "clickadu.com", "clickaine.com",
            "monetag.com", "ad-maven.com", "adshostnet.com", "pushground.com",
            "adpushup.com", "outbrain.com", "taboola.com",
            "mgid.com", "adroll.com", "criteo.com", "criteo.net", "pubmatic.com",
            "openx.net", "rubiconproject.com", "smartadserver.com", "adskeeper.com"));
    private static final Pattern AD_PATH = Pattern.compile(
            "/(?:ads|adserver|adverts|advertisements|popunder|popads|vast|vpaid)(?:/|[.](?:js|xml|php)$)"
            + "|/(?:adsbygoogle|prebid|popunder|adserver|adservice|vast-tag)(?:[.]min)?[.]js$");

    private AdFilter() {}

    static boolean blocks(String host, String path, boolean mainFrame) {
        if (host == null) return false;
        String name = host.toLowerCase(Locale.ROOT);
        if (name.endsWith(".")) name = name.substring(0, name.length() - 1);
        if (name.startsWith("ads.") || name.startsWith("adserver.")) return true;
        while (true) {
            if (NETWORKS.contains(name)) return true;
            int dot = name.indexOf('.');
            if (dot < 0) break;
            name = name.substring(dot + 1);
        }
        return !mainFrame && path != null && AD_PATH.matcher(path.toLowerCase(Locale.ROOT)).find();
    }
}
