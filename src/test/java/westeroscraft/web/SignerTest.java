package westeroscraft.web;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignerTest {
    @Test
    void matchesTheWebsitesFixedVector() {
        String base = Signer.base("1766174400", "abcdefghijklmnop", "POST", "/api/mc/v1/messages", "{\"v\":1}");
        assertEquals("5c46c5d264b95683ea863e53e38f0d5cc6c225f1b9e40236ac6c89add14cf4da", Signer.sign("test-secret", base));
    }

    @Test
    void noncesAreFreshAndInTheSitesFormat() {
        String a = Signer.nonce();
        assertNotEquals(a, Signer.nonce());
        assertTrue(a.matches("[A-Za-z0-9_-]{16,64}"));
    }

    @Test
    void readsDashlessUuidsFromTheSite() {
        UUID uuid = SiteClient.parseUuid("0f1e2d3c4b5a69788796a5b4c3d2e1f0");
        assertEquals("0f1e2d3c-4b5a-6978-8796-a5b4c3d2e1f0", uuid.toString());
    }
}
