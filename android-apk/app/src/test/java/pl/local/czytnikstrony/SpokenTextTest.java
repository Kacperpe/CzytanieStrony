package pl.local.czytnikstrony;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SpokenTextTest {

    private static void pl(String in, String out) { assertEquals(out, SpokenText.forSpeech(in, "pl")); }

    @Test public void years() {
        pl("W 2026 roku.", "W dwa tysiące dwudziestym szóstym roku.");
        pl("Od 1989 r. rośnie.", "Od tysiąc dziewięćset osiemdziesiątego dziewiątego roku rośnie.");
        pl("Koniec w 2026.", "Koniec w dwa tysiące dwudziestym szóstym.");
        pl("Lata 80. były dobre.", "Lata osiemdziesiąte były dobre.");
        pl("To były lata 90. Potem", "To były lata dziewięćdziesiąte. Potem");
        pl("W latach 90. XX wieku", "W latach dziewięćdziesiątych dwudziestego wieku");
    }

    @Test public void datesAndTimes() {
        pl("28 grudnia 2026 r. o 12:30", "dwudziestego ósmego grudnia dwa tysiące dwudziestego szóstego roku o dwunastej trzydzieści");
        pl("dnia 03.05.2024 r. rano", "dnia trzeciego maja dwa tysiące dwudziestego czwartego roku rano");
    }

    @Test public void moneyAndUnits() {
        pl("1250 rowerów za 3,5 mln zł", "tysiąc dwieście pięćdziesiąt rowerów za trzy i pół miliona złotych");
        pl("1 zł, 2 zł, 12,50 zł", "jeden złoty, dwa złote, dwanaście złotych pięćdziesiąt groszy");
        pl("$5 mld", "pięć miliardów dolarów");
        pl("47% i -5°C", "czterdzieści siedem procent i minus pięć stopni Celsjusza");
        pl("2 godz. i 22 min", "dwie godziny i dwadzieścia dwie minuty");
    }

    @Test public void words() {
        pl("25-letni", "dwudziestopięcioletni");
        pl("np. OpenAI, m.in. tu itd. Dalej", "na przykład Open ej aj, między innymi tu i tak dalej. Dalej");
        pl("wersja 2.0.4", "wersja dwa kropka zero kropka cztery");
        pl("zobacz https://www.example.com/a/b?c=1", "zobacz example.com");
        pl("Zwykłe zdanie bez liczb.", "Zwykłe zdanie bez liczb.");
    }

    @Test public void english() {
        assertEquals("In 1989 they sold one thousand two hundred and fifty bikes, for example here.",
            SpokenText.forSpeech("In 1989 they sold 1,250 bikes, e.g. here.", "en"));
    }
}
