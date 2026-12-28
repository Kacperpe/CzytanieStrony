package pl.local.czytnikstrony;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/** Udawany serwer Gemini: sprawdza zapytania i kolejność przełączania modeli. */
public class GeminiClientTest {

    private ServerSocket server;
    private String oldBase;
    private final Deque<Object[]> replies = new ArrayDeque<>();
    private final List<String> requests = new ArrayList<>();

    @Before public void start() throws Exception {
        server = new ServerSocket(0, 10, InetAddress.getByName("127.0.0.1"));
        oldBase = GeminiClient.base;
        GeminiClient.base = "http://127.0.0.1:" + server.getLocalPort() + "/models";
        Thread t = new Thread(() -> {
            try { while (true) serve(server.accept()); } catch (Exception ignored) {}
        });
        t.setDaemon(true);
        t.start();
    }

    @After public void stop() throws Exception { GeminiClient.base = oldBase; server.close(); }

    private void serve(Socket s) throws Exception {
        InputStream in = s.getInputStream();
        StringBuilder head = new StringBuilder();
        while (head.indexOf("\r\n\r\n") < 0) head.append((char) in.read());
        int len = 0;
        for (String l : head.toString().split("\r\n"))
            if (l.toLowerCase().startsWith("content-length:")) len = Integer.parseInt(l.substring(15).trim());
        byte[] body = new byte[len];
        for (int off = 0; off < len; ) off += in.read(body, off, len - off);
        requests.add(head + new String(body, StandardCharsets.UTF_8));
        Object[] r = replies.poll();
        byte[] out = ((String) r[1]).getBytes(StandardCharsets.UTF_8);
        s.getOutputStream().write(("HTTP/1.1 " + r[0] + " X\r\nContent-Length: " + out.length + "\r\nConnection: close\r\n\r\n")
            .getBytes(StandardCharsets.UTF_8));
        s.getOutputStream().write(out);
        s.close();
    }

    private static String answer(String text) throws Exception {
        return new JSONObject().put("candidates", new JSONArray().put(new JSONObject().put("content",
            new JSONObject().put("parts", new JSONArray().put(new JSONObject().put("text", text)))))).toString();
    }

    @Test public void translatesInOrderAndKeepsKeyOutOfUrl() throws Exception {
        replies.add(new Object[]{200, answer("[[1]] Żółty kot.\n[[2]] Drugi\nakapit.")});
        assertEquals(Arrays.asList("Żółty kot.", "Drugi akapit."),
            GeminiClient.translate("SEKRET", Arrays.asList("Yellow cat.", "Second."), "pl"));
        String q = requests.get(0);
        assertFalse(q.split("\r\n")[0].contains("SEKRET"));
        assertTrue(q.contains("[[2]] Second."));
    }

    @Test public void triesNextModelOnLimit() throws Exception {
        replies.add(new Object[]{429, "{}"});
        replies.add(new Object[]{200, answer("[[1]] Kot")});
        assertEquals(Arrays.asList("Kot"), GeminiClient.translate("K", Arrays.asList("Cat"), "pl"));
        assertTrue(requests.get(1).contains(GeminiClient.MODELS[1]));
    }

    @Test public void badKeyStopsAtOnce() throws Exception {
        replies.add(new Object[]{403, "{}"});
        try { GeminiClient.translate("K", Arrays.asList("Cat"), "pl"); fail(); }
        catch (GeminiClient.ApiException e) { assertEquals(403, e.code); }
        assertEquals(1, requests.size());
    }

    @Test public void incompleteOrBlockedAnswerIsAnError() throws Exception {
        for (String bad : new String[]{answer("[[1]] a\n[[3]] c"), "{\"promptFeedback\":{}}"}) {
            try { GeminiClient.parse(bad, 3); fail(); } catch (GeminiClient.ApiException expected) { }
        }
    }
}
