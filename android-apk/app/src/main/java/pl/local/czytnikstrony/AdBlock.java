package pl.local.czytnikstrony;

import android.webkit.WebResourceResponse;

import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Blokuje sieci reklamowe i śledzące podczas wczytywania strony.
 * Celowo nie ma tu systemów subskrypcji ani logowania — muszą działać normalnie.
 */
final class AdBlock {

    private static final Set<String> HOSTS = new HashSet<>(Arrays.asList(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com", "googletagservices.com",
        "google-analytics.com", "adservice.google.com", "amazon-adsystem.com", "criteo.com", "criteo.net",
        "taboola.com", "outbrain.com", "adnxs.com", "rubiconproject.com", "pubmatic.com", "openx.net",
        "casalemedia.com", "indexww.com", "smartadserver.com", "adform.net", "adocean.pl", "gemius.pl",
        "rtbhouse.com", "creativecdn.com", "scorecardresearch.com", "quantserve.com", "hotjar.com",
        "teads.tv", "moatads.com", "bidswitch.net", "3lift.com", "sharethrough.com", "yieldlove.com",
        "adsafeprotected.com", "doubleverify.com", "media.net", "zemanta.com", "revcontent.com", "mgid.com",
        "onesignal.com", "pushpushgo.com", "chartbeat.com", "chartbeat.net", "adsrvr.org", "sascdn.com",
        "onetrack.pl", "ads-twitter.com", "popads.net", "propellerads.com"));

    private AdBlock() {}

    /** Czy host (albo jego domena nadrzędna) jest na liście. */
    static boolean blocked(String host) {
        if (host == null) return false;
        String h = host.toLowerCase(Locale.ROOT);
        while (!h.isEmpty()) {
            if (HOSTS.contains(h)) return true;
            int dot = h.indexOf('.');
            if (dot < 0) return false;
            h = h.substring(dot + 1);
        }
        return false;
    }

    static WebResourceResponse emptyResponse() {
        return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
    }
}
