package pl.local.czytnikstrony;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Zamienia liczby, daty, jednostki i skróty na słowa przed syntezą.
 *
 * Supertonic czyta surowe znaki (bez espeak-ng) i po polsku przekręca cyfry
 * („1250”, „3,5 mln zł”), a te same liczby zapisane słowami czyta poprawnie.
 * Tekst na ekranie się nie zmienia — to dotyczy tylko tego, co dostaje głos.
 */
final class SpokenText {

    private SpokenText() {}

    static String forSpeech(String text, String lang) {
        if (text == null || text.isEmpty()) return "";
        try {
            String t = URL.matcher(text).replaceAll("$1");
            t = "en".equals(lang) ? english(t) : polish(t);
            return t.replaceAll("[ \\u00A0]{2,}", " ").trim();
        } catch (RuntimeException e) {
            return text; // lepiej przeczytać oryginał niż przerwać czytanie
        }
    }

    private interface Fn { String apply(Matcher m); }

    private static String sub(Pattern p, String s, Fn f) {
        Matcher m = p.matcher(s);
        StringBuffer sb = new StringBuffer();
        while (m.find()) m.appendReplacement(sb, Matcher.quoteReplacement(f.apply(m)));
        m.appendTail(sb);
        return sb.toString();
    }

    private static Pattern re(String s) { return Pattern.compile(s, Pattern.UNICODE_CASE); }
    private static Pattern rei(String s) { return Pattern.compile(s, Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE); }

    private static final Pattern URL = rei("https?://(?:www\\.)?([^/\\s]+)\\S*");

    // Granice „słowa” działające też dla polskich liter
    private static final String B = "(?<![\\p{L}\\d])";
    private static final String E = "(?![\\p{L}\\d])";
    private static final String SP = "[ \\u00A0\\u202F]";

    // ── Polski: słowniki ─────────────────────────────────────────────────

    private static final String[] ONES = {"zero", "jeden", "dwa", "trzy", "cztery", "pięć", "sześć", "siedem", "osiem",
        "dziewięć", "dziesięć", "jedenaście", "dwanaście", "trzynaście", "czternaście", "piętnaście", "szesnaście",
        "siedemnaście", "osiemnaście", "dziewiętnaście"};
    private static final String[] TENS = {"", "", "dwadzieścia", "trzydzieści", "czterdzieści", "pięćdziesiąt",
        "sześćdziesiąt", "siedemdziesiąt", "osiemdziesiąt", "dziewięćdziesiąt"};
    private static final String[] HUNDREDS = {"", "sto", "dwieście", "trzysta", "czterysta", "pięćset", "sześćset",
        "siedemset", "osiemset", "dziewięćset"};
    private static final String[][] SCALES = {null, {"tysiąc", "tysiące", "tysięcy"}, {"milion", "miliony", "milionów"},
        {"miliard", "miliardy", "miliardów"}};

    // Rdzenie liczebników porządkowych (mianownik r.m.)
    private static final String[] ORD = {"zerowy", "pierwszy", "drugi", "trzeci", "czwarty", "piąty", "szósty", "siódmy",
        "ósmy", "dziewiąty", "dziesiąty", "jedenasty", "dwunasty", "trzynasty", "czternasty", "piętnasty", "szesnasty",
        "siedemnasty", "osiemnasty", "dziewiętnasty"};
    private static final String[] ORD_TENS = {"", "", "dwudziesty", "trzydziesty", "czterdziesty", "pięćdziesiąty",
        "sześćdziesiąty", "siedemdziesiąty", "osiemdziesiąty", "dziewięćdziesiąty"};
    private static final String[] ORD_HUNDREDS = {"", "setny", "dwusetny", "trzechsetny", "czterechsetny", "pięćsetny",
        "sześćsetny", "siedemsetny", "osiemsetny", "dziewięćsetny"};
    private static final String[] ORD_THOUSANDS = {"", "tysięczny", "dwutysięczny", "trzytysięczny"};

    // Formy w złożeniach: 25-letni → dwudziestopięcioletni
    private static final String[] COMB = {"", "jedno", "dwu", "trzy", "cztero", "pięcio", "sześcio", "siedmio", "ośmio",
        "dziewięcio", "dziesięcio", "jedenasto", "dwunasto", "trzynasto", "czternasto", "piętnasto", "szesnasto",
        "siedemnasto", "osiemnasto", "dziewiętnasto"};
    private static final String[] COMB_TENS = {"", "", "dwudziesto", "trzydziesto", "czterdziesto", "pięćdziesięcio",
        "sześćdziesięcio", "siedemdziesięcio", "osiemdziesięcio", "dziewięćdziesięcio"};

    private static final String MONTHS = "stycznia|lutego|marca|kwietnia|maja|czerwca|lipca|sierpnia|września|października|listopada|grudnia";

    /** skrót → {1, 2–4, 5+, ułamek (dopełniacz lp.)} */
    private static final Map<String, String[]> UNITS = new HashMap<>();
    private static void u(String k, String one, String few, String many, String frac) {
        UNITS.put(k, new String[]{one, few, many, frac});
    }
    static {
        u("%", "procent", "procent", "procent", "procent");
        u("‰", "promil", "promile", "promili", "promila");
        u("zł", "złoty", "złote", "złotych", "złotego");
        u("PLN", "złoty", "złote", "złotych", "złotego");
        u("gr", "grosz", "grosze", "groszy", "grosza");
        u("€", "euro", "euro", "euro", "euro");
        u("EUR", "euro", "euro", "euro", "euro");
        u("$", "dolar", "dolary", "dolarów", "dolara");
        u("USD", "dolar", "dolary", "dolarów", "dolara");
        u("£", "funt", "funty", "funtów", "funta");
        u("km/h", "kilometr na godzinę", "kilometry na godzinę", "kilometrów na godzinę", "kilometra na godzinę");
        u("m/s", "metr na sekundę", "metry na sekundę", "metrów na sekundę", "metra na sekundę");
        u("km", "kilometr", "kilometry", "kilometrów", "kilometra");
        u("m", "metr", "metry", "metrów", "metra");
        u("cm", "centymetr", "centymetry", "centymetrów", "centymetra");
        u("mm", "milimetr", "milimetry", "milimetrów", "milimetra");
        u("m²", "metr kwadratowy", "metry kwadratowe", "metrów kwadratowych", "metra kwadratowego");
        u("m2", "metr kwadratowy", "metry kwadratowe", "metrów kwadratowych", "metra kwadratowego");
        u("km²", "kilometr kwadratowy", "kilometry kwadratowe", "kilometrów kwadratowych", "kilometra kwadratowego");
        u("m³", "metr sześcienny", "metry sześcienne", "metrów sześciennych", "metra sześciennego");
        u("m3", "metr sześcienny", "metry sześcienne", "metrów sześciennych", "metra sześciennego");
        u("ha", "hektar", "hektary", "hektarów", "hektara");
        u("kg", "kilogram", "kilogramy", "kilogramów", "kilograma");
        u("g", "gram", "gramy", "gramów", "grama");
        u("mg", "miligram", "miligramy", "miligramów", "miligrama");
        u("l", "litr", "litry", "litrów", "litra");
        u("ml", "mililitr", "mililitry", "mililitrów", "mililitra");
        u("°C", "stopień Celsjusza", "stopnie Celsjusza", "stopni Celsjusza", "stopnia Celsjusza");
        u("°", "stopień", "stopnie", "stopni", "stopnia");
        u("kW", "kilowat", "kilowaty", "kilowatów", "kilowata");
        u("MW", "megawat", "megawaty", "megawatów", "megawata");
        u("GW", "gigawat", "gigawaty", "gigawatów", "gigawata");
        u("kWh", "kilowatogodzina", "kilowatogodziny", "kilowatogodzin", "kilowatogodziny");
        u("MWh", "megawatogodzina", "megawatogodziny", "megawatogodzin", "megawatogodziny");
        u("MB", "megabajt", "megabajty", "megabajtów", "megabajta");
        u("GB", "gigabajt", "gigabajty", "gigabajtów", "gigabajta");
        u("TB", "terabajt", "terabajty", "terabajtów", "terabajta");
        u("Hz", "herc", "herce", "herców", "herca");
        u("GHz", "gigaherc", "gigaherce", "gigaherców", "gigaherca");
        u("min", "minuta", "minuty", "minut", "minuty");
        u("godz", "godzina", "godziny", "godzin", "godziny");
        u("h", "godzina", "godziny", "godzin", "godziny");
        u("s", "sekunda", "sekundy", "sekund", "sekundy");
        u("sek", "sekunda", "sekundy", "sekund", "sekundy");
        u("pkt", "punkt", "punkty", "punktów", "punktu");
        u("proc", "procent", "procent", "procent", "procent");
        u("os", "osoba", "osoby", "osób", "osoby");
        u("szt", "sztuka", "sztuki", "sztuk", "sztuki");
        u("tys", "tysiąc", "tysiące", "tysięcy", "tysiąca");
        u("mln", "milion", "miliony", "milionów", "miliona");
        u("mld", "miliard", "miliardy", "miliardów", "miliarda");
        u("bln", "bilion", "biliony", "bilionów", "biliona");
    }
    private static final String FEMININE = "|godz|h|min|s|sek|os|szt|kWh|MWh|";

    // Liczba: 1 250 | 1.250.000 | 12345, opcjonalnie z częścią po przecinku/kropce
    private static final String INT = "\\d{1,3}(?:" + SP + "\\d{3})+(?!\\d)|\\d{1,3}(?:\\.\\d{3}){2,}(?!\\d)|\\d+";
    private static final String NUM = "(" + INT + ")(?:[,.](\\d+))?";

    private static String unitAlternatives(boolean scalesOnly) {
        java.util.List<String> keys = new java.util.ArrayList<>();
        for (String k : UNITS.keySet()) if (!scalesOnly || k.equals("tys") || k.equals("mln") || k.equals("mld") || k.equals("bln")) keys.add(k);
        java.util.Collections.sort(keys, (a, b) -> b.length() - a.length());
        StringBuilder sb = new StringBuilder();
        for (String k : keys) { if (sb.length() > 0) sb.append('|'); sb.append(Pattern.quote(k)); }
        return sb.toString();
    }

    private static final String UNIT_ALT = unitAlternatives(false);
    private static final String SCALE_ALT = unitAlternatives(true);

    private static final Pattern PL_SCALED = re("(?<![\\p{L}\\d.,])([$€£]?)" + NUM + SP + "?(" + SCALE_ALT + ")" + E + "\\.?(?:" + SP + "?(" + UNIT_ALT + ")" + E + ")?");
    private static final Pattern PL_UNIT = re("(?<![\\p{L}\\d.,])" + NUM + SP + "?(" + UNIT_ALT + ")" + E + "(\\.(?=" + SP + "*[\\p{Ll}\\d,)]))?");
    private static final Pattern PL_PREFIX_CUR = re("([$€£])" + SP + "?" + NUM);
    private static final Pattern PL_DATE = rei(B + "(\\d{1,2})" + SP + "(" + MONTHS + ")(?:" + SP + "(\\d{4})(?:" + SP + "?(?:roku|r\\.|r" + E + "))?)?");
    private static final Pattern PL_NUM_DATE = re(B + "(\\d{1,2})\\.(\\d{1,2})\\.(\\d{4})" + E + "(?:" + SP + "?(?:roku|r\\.))?");
    private static final Pattern PL_YEAR_LOC = rei(B + "(w|we|po)" + SP + "(\\d{4})" + SP + "?(?:roku|r\\.|r" + E + ")");
    private static final Pattern PL_YEAR_GEN = rei(B + "(\\d{4})" + SP + "?(?:roku|r\\.|r" + E + ")");
    private static final Pattern PL_YEAR_BARE = rei(B + "(w)" + SP + "((?:19|20)\\d{2})(?=\\s*(?:[.;:!?)]|,(?!\\d)|$))");
    private static final Pattern PL_PRICE = re("(?<![\\p{L}\\d.,])(" + INT + ")[,.](\\d{2})" + SP + "?(?:zł|PLN)" + E);
    private static final Pattern PL_YEAR_NOM = rei(B + "(rok|roku)" + SP + "(\\d{4})" + E);
    private static final Pattern PL_YEAR_NOM2 = rei(B + "(\\d{4})" + SP + "rok" + E);
    private static final Pattern PL_DECADE = rei(B + "(lata|latach|lat)" + SP + "(\\d0)" + E + "\\.?(?=(" + SP + "?(?-i:(?![XVI]+" + SP + "w)\\p{Lu})|\\s*$)?)");
    private static final Pattern PL_TIME = rei("(?:" + B + "(o|po|do|od|przed|około|ok\\.)" + SP + "(?:(?:godz\\.|godzinie|godziny)" + SP + ")?)?" + B + "([01]?\\d|2[0-3]):([0-5]\\d)(?!\\d|:)");
    private static final Pattern PL_CENTURY = re(B + "([Ww]e?" + SP + ")?([XVI]{1,5})" + SP + "(w\\.|wieku|wiek)(?!\\p{L})");
    private static final Pattern PL_COMB = re(B + "(\\d{1,2}|100)-(?=(?:letni|lecie|leci|osobow|dniow|godzinn|minutow|metrow|kilometrow|procentow|calow|krotn|stopniow|piętrow|tygodniow|miesięczn|tysięczn))");
    private static final Pattern PL_ORD_SUFFIX = re("(\\d)-(?:tych|ty|ta|te|tym|tą|go|mu|sty|szy|gi|my)" + E);
    private static final Pattern PL_VERSION = re("(?<![\\d,])\\d+(?:\\.\\d+){2,}");
    private static final Pattern PL_RANGE = re("(\\d)" + SP + "?[-–—]" + SP + "?(?=\\d)");
    private static final Pattern PL_MINUS = re("(?<![\\p{L}\\d])[-−–](?=\\d)");
    private static final Pattern PL_NUM = re("(\\p{L})?(?<!\\d)" + NUM + "(\\p{L})?");

    private static final String[][] PL_ABBR = {
        {"np\\.", "na przykład"}, {"m\\.in\\.", "między innymi"}, {"m\\. in\\.", "między innymi"},
        {"tzn\\.", "to znaczy"}, {"tj\\.", "to jest"}, {"tzw\\.", "tak zwany"}, {"ok\\.", "około"},
        {"ww\\.", "wyżej wymieniony"}, {"wg", "według"}, {"dr", "doktor"}, {"prof\\.", "profesor"},
        {"inż\\.", "inżynier"}, {"mgr", "magister"}, {"nr", "numer"}, {"(?<=na |przy |z |od |do )ul\\.", "ulicy"}, {"ul\\.", "ulica"}, {"al\\.", "aleja"},
        {"św\\.", "święty"}, {"godz\\.", "godzina"}, {"tel\\.", "telefon"}, {"str\\.", "strona"},
        {"pt\\.", "pod tytułem"}, {"ds\\.", "do spraw"}, {"woj\\.", "województwo"}, {"p\\.n\\.e\\.", "przed naszą erą"},
        {"n\\.p\\.m\\.", "nad poziomem morza"}, {"vs\\.?", "kontra"}, {"red\\.", "redaktor"}, {"gen\\.", "generał"},
        {"AI", "ej aj"}, {"UE", "u e"}, {"PKB", "pe ka be"}, {"VAT", "wat"}, {"CO2|CO₂", "ce o dwa"}
    };
    private static final Pattern[] PL_ABBR_P = new Pattern[PL_ABBR.length];
    static {
        for (int i = 0; i < PL_ABBR.length; i++) PL_ABBR_P[i] = re(B + "(?:" + PL_ABBR[i][0] + ")" + (PL_ABBR[i][0].endsWith("\\.") ? "" : E));
    }
    // Te skróty często kończą zdanie — wtedy kropka musi zostać.
    private static final Pattern PL_ETC = re(B + "(itd|itp)\\.(" + SP + "+\\p{Lu}|\\s*$)?");

    // ── Polski ───────────────────────────────────────────────────────────

    static String polish(String s) {
        s = sub(PL_ETC, s, m -> (m.group(1).equals("itd") ? "i tak dalej" : "i tym podobne") + (m.group(2) != null ? "." + m.group(2) : ""));
        s = sub(PL_NUM_DATE, s, m -> {
            int d = Integer.parseInt(m.group(1)), mo = Integer.parseInt(m.group(2));
            if (d < 1 || d > 31 || mo < 1 || mo > 12) return m.group();
            return ordinal(d, 'g') + " " + MONTHS.split("\\|")[mo - 1] + " " + ordinal(Integer.parseInt(m.group(3)), 'g') + " roku";
        });
        s = sub(PL_DATE, s, m -> {
            int d = Integer.parseInt(m.group(1));
            if (d < 1 || d > 31) return m.group();
            return ordinal(d, 'g') + " " + m.group(2) + (m.group(3) != null ? " " + ordinal(Integer.parseInt(m.group(3)), 'g') + " roku" : "");
        });
        s = sub(PL_YEAR_LOC, s, m -> m.group(1) + " " + ordinal(Integer.parseInt(m.group(2)), 'l') + " roku");
        s = sub(PL_YEAR_GEN, s, m -> ordinal(Integer.parseInt(m.group(1)), 'g') + " roku");
        s = sub(PL_YEAR_BARE, s, m -> m.group(1) + " " + ordinal(Integer.parseInt(m.group(2)), 'l'));
        s = sub(PL_YEAR_NOM, s, m -> m.group(1) + " " + ordinal(Integer.parseInt(m.group(2)), m.group(1).equalsIgnoreCase("rok") ? 'n' : 'g'));
        s = sub(PL_YEAR_NOM2, s, m -> ordinal(Integer.parseInt(m.group(1)), 'n') + " rok");
        s = sub(PL_DECADE, s, m -> {
            int n = Integer.parseInt(m.group(2));
            if (n < 20) return m.group();
            String w = ORD_TENS[n / 10];
            String end = m.group(1).equalsIgnoreCase("lata") ? "e" : "ych";
            return m.group(1) + " " + w.substring(0, w.length() - 1) + end + (m.group(3) != null ? "." : "");
        });
        s = sub(PL_CENTURY, s, m -> {
            int n = roman(m.group(2));
            if (n < 1 || n > 21) return m.group();
            boolean in = m.group(1) != null;
            String word = m.group(3);
            char c = word.equals("wiek") ? 'n' : in ? 'l' : 'g';
            return (in ? m.group(1) : "") + ordinal(n, c) + (c == 'n' ? " wiek" : " wieku");
        });
        s = sub(PL_TIME, s, m -> {
            int h = Integer.parseInt(m.group(2)), mi = Integer.parseInt(m.group(3));
            String prep = m.group(1);
            String hour = h == 0 ? "zero" : ordinal(h, prep != null ? 'k' : 'f');
            String min = mi == 0 ? "" : mi < 10 ? " zero " + cardinal(mi) : " " + cardinal(mi);
            return (prep != null ? (prep.equalsIgnoreCase("ok.") ? "około" : prep) + " " : "") + hour + min;
        });
        s = sub(PL_COMB, s, m -> combining(Integer.parseInt(m.group(1))));
        s = PL_ORD_SUFFIX.matcher(s).replaceAll("$1");
        s = sub(PL_VERSION, s, m -> {
            if (m.group().matches("\\d{1,3}(\\.\\d{3}){2,}")) return m.group().replace(".", "");
            StringBuilder sb = new StringBuilder();
            for (String p : m.group().split("\\.")) sb.append(sb.length() > 0 ? " kropka " : "").append(digitsOrNumber(p));
            return sb.toString();
        });
        s = PL_MINUS.matcher(s).replaceAll("minus ");
        s = PL_RANGE.matcher(s).replaceAll("$1 – ");
        s = sub(PL_SCALED, s, m -> {
            String cur = m.group(5) != null ? m.group(5) : m.group(1).isEmpty() ? null : m.group(1);
            return number(m.group(2), m.group(3), false) + " " + unit(m.group(4), m.group(2), m.group(3))
                + (cur != null ? " " + UNITS.get(cur)[2] : "");
        });
        s = sub(PL_PREFIX_CUR, s, m -> number(m.group(2), m.group(3), false) + " " + unit(m.group(1), m.group(2), m.group(3)));
        s = sub(PL_PRICE, s, m -> {
            int gr = Integer.parseInt(m.group(2));
            return number(m.group(1), null, false) + " " + unit("zł", m.group(1), null)
                + (gr > 0 ? " " + number(String.valueOf(gr), null, false) + " " + unit("gr", String.valueOf(gr), null) : "");
        });
        s = sub(PL_UNIT, s, m -> number(m.group(1), m.group(2), FEMININE.contains("|" + m.group(3) + "|"))
            + " " + unit(m.group(3), m.group(1), m.group(2)));
        s = s.replaceAll("(?<=\\p{Ll})AI(?!\\p{L})", " ej aj");
        for (int i = 0; i < PL_ABBR.length; i++) s = PL_ABBR_P[i].matcher(s).replaceAll(PL_ABBR[i][1]);
        s = sub(PL_NUM, s, m -> (m.group(1) != null ? m.group(1) + " " : "") + number(m.group(2), m.group(3), false)
            + (m.group(4) != null ? " " + m.group(4) : ""));
        return s.replace("%", " procent").replace("&", " i ").replace("+", " plus ").replace("=", " równa się ").replace("°", " stopni");
    }

    private static String clean(String digits) { return digits.replaceAll("\\D", ""); }

    private static String unit(String unit, String intPart, String frac) {
        String[] f = UNITS.get(unit);
        if (frac != null) return f[3];
        String d = clean(intPart);
        return f[pluralForm(d.length() > 12 ? 5 : Long.parseLong(d))];
    }

    /** 0 = jeden, 1 = 2–4, 2 = reszta. */
    private static int pluralForm(long n) {
        if (n == 1) return 0;
        long t = n % 10, h = n % 100;
        return t >= 2 && t <= 4 && (h < 12 || h > 14) ? 1 : 2;
    }

    private static String digitsOrNumber(String d) {
        if (d.length() > 12 || (d.length() > 1 && d.charAt(0) == '0')) {
            StringBuilder sb = new StringBuilder();
            for (char c : d.toCharArray()) sb.append(sb.length() > 0 ? " " : "").append(ONES[c - '0']);
            return sb.toString();
        }
        return cardinal(Long.parseLong(d));
    }

    private static String number(String intPart, String frac, boolean feminine) {
        String whole = digitsOrNumber(clean(intPart));
        if (frac == null) {
            if (feminine) {
                if (whole.equals("jeden")) return "jedna";
                if (whole.equals("dwa") || whole.endsWith(" dwa")) return whole.substring(0, whole.length() - 1) + "ie";
            }
            return whole;
        }
        if (frac.equals("5")) return whole.equals("zero") ? "pół" : whole + " i pół";
        return whole + " przecinek " + digitsOrNumber(frac);
    }

    static String cardinal(long n) {
        if (n == 0) return "zero";
        StringBuilder sb = new StringBuilder();
        for (int s = 3; s >= 0; s--) {
            long div = s == 3 ? 1_000_000_000L : s == 2 ? 1_000_000L : s == 1 ? 1000L : 1L;
            long part = n / div;
            n %= div;
            if (part == 0) continue;
            if (sb.length() > 0) sb.append(' ');
            if (s == 0) sb.append(below1000((int) part));
            else {
                if (part >= 1000) sb.append(cardinal(part)).append(' ');
                else if (part > 1) sb.append(below1000((int) part)).append(' ');
                sb.append(SCALES[s][pluralForm(part)]);
            }
        }
        return sb.toString();
    }

    private static String below1000(int n) {
        StringBuilder sb = new StringBuilder(HUNDREDS[n / 100]);
        n %= 100;
        if (n >= 20) { if (sb.length() > 0) sb.append(' '); sb.append(TENS[n / 10]); n %= 10; }
        if (n > 0) { if (sb.length() > 0) sb.append(' '); sb.append(ONES[n]); }
        return sb.toString();
    }

    /** n = mianownik r.m., g = dopełniacz, l = miejscownik, f = mianownik r.ż., k = zależny r.ż. */
    static String ordinal(int n, char c) {
        if (n >= 4000) return cardinal(n);
        if (n >= 1000 && n % 1000 == 0) return decline(ORD_THOUSANDS[n / 1000], c);
        StringBuilder sb = new StringBuilder();
        if (n >= 1000) { sb.append(cardinal(n / 1000 * 1000)).append(' '); n %= 1000; }
        if (n >= 100) {
            if (n % 100 == 0) return sb.append(decline(ORD_HUNDREDS[n / 100], c)).toString();
            sb.append(HUNDREDS[n / 100]).append(' ');
            n %= 100;
        }
        if (n >= 20) {
            sb.append(decline(ORD_TENS[n / 10], c));
            if (n % 10 > 0) sb.append(' ').append(decline(ORD[n % 10], c));
        } else sb.append(decline(ORD[n], c));
        return sb.toString();
    }

    private static String decline(String w, char c) {
        boolean soft = w.endsWith("i");                      // drugi, trzeci
        String stem = w.substring(0, w.length() - 1);
        boolean trzeci = w.equals("trzeci");
        switch (c) {
            case 'g': return soft ? w + "ego" : stem + "ego";
            case 'l': return w + "m";
            case 'f': return trzeci ? "trzecia" : stem + "a";
            case 'k': return soft ? w + "ej" : stem + "ej";
            default:  return w;
        }
    }

    private static String combining(int n) {
        if (n == 100) return "stu";
        if (n < 20) return n == 0 ? "zero" : COMB[n];
        return COMB_TENS[n / 10] + COMB[n % 10];
    }

    private static int roman(String r) {
        int sum = 0, prev = 0;
        for (int i = r.length() - 1; i >= 0; i--) {
            int v = r.charAt(i) == 'X' ? 10 : r.charAt(i) == 'V' ? 5 : 1;
            sum += v < prev ? -v : v;
            prev = Math.max(prev, v);
        }
        return sum;
    }

    // ── Angielski (model radzi sobie z liczbami, poza „1,250” i skrótami) ─

    private static final String[] EN_ONES = {"zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
        "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"};
    private static final String[] EN_TENS = {"", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"};
    private static final Pattern EN_GROUPED = re("([$€£])?(?<![\\d,.])(\\d{1,3}(?:,\\d{3})+)(?![\\d,]*\\d)(?!\\.\\d)");

    static String english(String s) {
        s = sub(EN_GROUPED, s, m -> {
            String d = clean(m.group(2));
            if (d.length() > 12) return m.group();
            String cur = m.group(1) == null ? "" : m.group(1).equals("$") ? " dollars" : m.group(1).equals("€") ? " euros" : " pounds";
            return englishNumber(Long.parseLong(d)) + cur;
        });
        return s.replaceAll("\\be\\.g\\.,?", "for example").replaceAll("\\bi\\.e\\.,?", "that is");
    }

    static String englishNumber(long n) {
        if (n < 20) return EN_ONES[(int) n];
        if (n < 100) return EN_TENS[(int) (n / 10)] + (n % 10 > 0 ? "-" + EN_ONES[(int) (n % 10)] : "");
        if (n < 1000) return EN_ONES[(int) (n / 100)] + " hundred" + (n % 100 > 0 ? " and " + englishNumber(n % 100) : "");
        long div = n >= 1_000_000_000L ? 1_000_000_000L : n >= 1_000_000L ? 1_000_000L : 1000L;
        String name = div == 1000L ? " thousand" : div == 1_000_000L ? " million" : " billion";
        return englishNumber(n / div) + name + (n % div > 0 ? " " + englishNumber(n % div) : "");
    }
}
