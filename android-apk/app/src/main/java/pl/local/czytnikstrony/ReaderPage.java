package pl.local.czytnikstrony;

/** Składa stronę trybu czytania: sama treść artykułu, własna typografia, bez skryptów. */
final class ReaderPage {

    static final String[] THEMES = {"auto", "light", "sepia", "dark"};

    private ReaderPage() {}

    static String themeLabel(String theme) {
        switch (theme) {
            case "light": return "Jasny";
            case "sepia": return "Sepia";
            case "dark":  return "Ciemny";
            default:      return "Jak w telefonie";
        }
    }

    /** Kolory: tło, tekst, przygaszony, link. */
    static String[] colors(String theme, boolean systemDark) {
        if ("sepia".equals(theme)) return new String[]{"#F6ECD9", "#3B2F20", "#7C6A52", "#8A4B12"};
        if ("dark".equals(theme) || ("auto".equals(theme) && systemDark))
            return new String[]{"#121218", "#E4E1EA", "#9C98A8", "#C6BFFF"};
        return new String[]{"#FFFFFF", "#1C1B22", "#66626F", "#5B4AE8"};
    }

    static String build(String title, String domain, String body, String[] c) {
        return "<!DOCTYPE html><html><head><meta charset=\"utf-8\">"
            + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
            + "<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; "
            + "img-src http: https: data:; style-src 'unsafe-inline'\">"
            + "<style>"
            + "body{margin:0 auto;padding:12px 20px 64px;max-width:42em;background:" + c[0] + ";color:" + c[1] + ";"
            + "font:18px/1.65 Georgia,'Noto Serif',serif;overflow-wrap:break-word}"
            + "h1,h2,h3,h4{font-family:sans-serif;line-height:1.25;margin:1.5em 0 .5em}"
            + "h1{font-size:1.6em;margin-top:.3em}h2{font-size:1.25em}h3,h4{font-size:1.08em}"
            + ".domain,.byline,figcaption{font-family:sans-serif;font-size:.8em;color:" + c[2] + "}"
            + "a{color:" + c[3] + "}img{max-width:100%;height:auto;border-radius:10px;display:block;margin:1.1em auto}"
            + "figure{margin:1.2em 0}blockquote{margin:1.2em 0;padding-left:1em;border-left:3px solid " + c[3] + "}"
            + "pre{overflow-x:auto;font-size:.85em}table{display:block;overflow-x:auto;border-collapse:collapse}"
            + "td,th{border:1px solid " + c[2] + ";padding:6px 8px}"
            + "</style></head><body>"
            + (domain.isEmpty() ? "" : "<div class=\"domain\">" + escape(domain) + "</div>")
            + (title.isEmpty() ? "" : "<h1>" + escape(title) + "</h1>")
            + body + "</body></html>";
    }

    /** Wersja dla artykułów zapisanych bez HTML (starsze wpisy, własny tekst). */
    static String fromText(String title, String text) {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (String line : text.split("\n")) {
            String p = line.trim();
            if (p.isEmpty()) continue;
            if (!(first && p.equals(title))) sb.append("<p>").append(escape(p)).append("</p>");
            first = false;
        }
        return sb.toString();
    }

    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
