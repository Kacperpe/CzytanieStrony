package pl.local.czytnikstrony;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Wczytuje stronę w (ukrytym) WebView i wyciąga z niej tytuł oraz treść artykułu. */
public final class ArticleExtractor {

    public interface Callback {
        void onProgress(int percent);
        void onResult(Page page, String errorOrNull);
    }

    /** Wynik wczytania strony. */
    static final class Page {
        String title = "";
        String text = "";                 // dla lektora
        String html = "";                 // oczyszczony HTML dla trybu czytania
        boolean subscribersOnly = false;  // strona oznacza artykuł jako płatny
    }

    private static String script;

    /** Readability (Mozilla) + własny skrypt, w osobnym zakresie, żeby nie kolidować ze stroną. */
    private static synchronized String script(Context ctx) throws IOException {
        if (script == null) {
            script = "(function(){" + asset(ctx, "reader/Readability.js") + "\n"
                + asset(ctx, "reader/extract.js") + "\nreturn czExtract();})()";
        }
        return script;
    }

    private static String asset(Context ctx, String path) throws IOException {
        try (InputStream in = ctx.getAssets().open(path)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] b = new byte[16384];
            int n;
            while ((n = in.read(b)) > 0) out.write(b, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private final WebView web;
    private final Handler main = new Handler(Looper.getMainLooper());
    private int session = 0;

    @SuppressLint("SetJavaScriptEnabled")
    ArticleExtractor(WebView web) {
        this.web = web;
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setLoadsImagesAutomatically(false);
        s.setMediaPlaybackRequiresUserGesture(true);
    }

    void cancel() {
        session++;
        try { web.stopLoading(); } catch (Exception ignored) {}
    }

    void extract(String url, Callback cb) {
        final int my = ++session;
        final boolean[] done = {false};
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView v, int p) { if (my == session) cb.onProgress(p); }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return !r.isForMainFrame() && AdBlock.blocked(r.getUrl().getHost()) ? AdBlock.emptyResponse() : null;
            }

            @Override public void onPageFinished(WebView view, String u) {
                if (done[0] || my != session) return;
                main.postDelayed(() -> {
                    if (done[0] || my != session) return;
                    done[0] = true;
                    run(my, cb);
                }, 900);
            }
        });
        main.postDelayed(() -> {
            if (done[0] || my != session) return;
            done[0] = true;
            run(my, cb);
        }, 25000);
        web.loadUrl(url);
    }

    private void run(int my, Callback cb) {
        final String js;
        try { js = script(web.getContext()); }
        catch (IOException e) { cb.onResult(new Page(), "Nie udało się wczytać trybu czytania."); return; }
        web.evaluateJavascript(js, value -> {
            if (my != session) return;
            Page p = new Page();
            try {
                String json = new JSONObject("{\"v\":" + value + "}").getString("v");
                JSONObject o = new JSONObject(json);
                p.title = o.optString("title", "").trim();
                p.text = o.optString("text", "");
                p.html = o.optString("html", "");
                p.subscribersOnly = o.optBoolean("subscribersOnly", false);
            } catch (Exception ignored) {}
            p.text = Reader.cleanText(p.text);
            if (p.text.length() < 40) {
                p.text = "";
                cb.onResult(p, "Nie znaleziono tekstu. Strona może wymagać logowania.");
                return;
            }
            if (!p.title.isEmpty() && !p.text.startsWith(p.title)) p.text = p.title + "\n\n" + p.text;
            cb.onResult(p, null);
        });
    }

    static String normalizeUrl(String raw) {
        if (raw == null) return null;
        String url = raw.trim();
        if (url.isEmpty()) return null;
        if (!url.startsWith("http://") && !url.startsWith("https://")) url = "https://" + url;
        return url;
    }

    /** Wyciąga adres z tekstu (np. „Tytuł https://…”); null gdy to nie link. */
    static String extractUrl(String v) {
        if (v == null) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("https?://\\S+").matcher(v);
        if (m.find() && v.length() < 600) return m.group();
        String t = v.trim();
        if (!t.contains(" ") && t.matches("[\\w.-]+\\.[a-z]{2,}(/\\S*)?")) return "https://" + t;
        return null;
    }
}
