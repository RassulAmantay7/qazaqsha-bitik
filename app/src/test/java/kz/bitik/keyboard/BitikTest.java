package kz.bitik.keyboard;

import static org.junit.Assert.assertEquals;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.Test;

public class BitikTest {
    private static Bitik.Options options(String flags) {
        Bitik.Options o = new Bitik.Options();
        o.old = flags.contains("o");
        o.yeniseiE = flags.contains("e");
        o.zhAsCh = flags.contains("c");
        return o;
    }

    @Test
    public void sentence() {
        assertEquals("𐰽𐰆𐰣𐰑𐰀:𐰾𐰀𐰤:𐰢𐰀𐰤𐰃:𐱅𐰇𐰾𐰃𐰤𐰀𐰾𐰃𐰤:𐰋𐰀?",
                Bitik.text("Сонда сен мені түсінесін бе?", options("")));
        assertEquals("𐰾𐰁𐰠𐰀𐰢, 𐰁𐰠𐰀𐰢! 2026:𐰖𐰃𐰞", Bitik.text("Сәлем, әлем! 2026 жыл", options("")));
    }

    /** cases.tsv веб-беттің нәтижесінен алынған: баптау, сөз, бітік. */
    @Test
    public void sameAsWebPage() throws Exception {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/cases.tsv"), StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) {
                String[] c = line.split("\t");
                assertEquals(c[0] + " " + c[1], c[2], Bitik.word(c[1], options(c[0])));
            }
        }
    }
}
