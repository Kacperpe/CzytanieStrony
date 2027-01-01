package pl.local.czytnikstrony;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ReaderModeTest {

    @Test public void blocksAdHostsAndSubdomains() {
        assertTrue(AdBlock.blocked("doubleclick.net"));
        assertTrue(AdBlock.blocked("securepubads.g.DoubleClick.net"));
        assertTrue(AdBlock.blocked("hit.gemius.pl"));
    }

    @Test public void keepsNormalHosts() {
        assertFalse(AdBlock.blocked("example.com"));
        assertFalse(AdBlock.blocked("notdoubleclick.net"));
        assertFalse(AdBlock.blocked("accounts.google.com"));
        assertFalse(AdBlock.blocked(null));
        assertFalse(AdBlock.blocked(""));
    }

    @Test public void textIsEscapedAndTitleNotRepeated() {
        assertEquals("<p>a &lt;b&gt; &amp; c</p><p>Tytuł</p>",
            ReaderPage.fromText("Tytuł", "Tytuł\n\na <b> & c\nTytuł"));
    }

    @Test public void pageEscapesTitle() {
        String p = ReaderPage.build("<script>", "x.pl", "<p>ok</p>", ReaderPage.colors("auto", true));
        assertTrue(p.contains("<h1>&lt;script&gt;</h1>"));
        assertTrue(p.contains("#121218"));
    }
}
