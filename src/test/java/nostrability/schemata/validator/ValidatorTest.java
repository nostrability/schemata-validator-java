package nostrability.schemata.validator;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ValidatorTest {
    static String hex(char c, int n) { return String.valueOf(c).repeat(n); }

    @Test void kind1Validates() {
        String event = String.format("{\"id\":\"%s\",\"pubkey\":\"%s\",\"created_at\":1700000000,\"kind\":1,\"tags\":[],\"content\":\"hello\",\"sig\":\"%s\"}", hex('a',64), hex('b',64), hex('c',128));
        var r = SchemataValidator.validateNote(event);
        assertTrue(r.valid(), "errors: " + r.errors());
    }

    @Test void missingPubkeyFails() {
        var r = SchemataValidator.validateNote("{\"kind\":1,\"content\":\"hello\"}");
        assertFalse(r.valid());
    }

    @Test void unknownKindWarning() {
        String event = String.format("{\"id\":\"%s\",\"pubkey\":\"%s\",\"created_at\":1700000000,\"kind\":99999,\"tags\":[],\"content\":\"\",\"sig\":\"%s\"}", hex('a',64), hex('b',64), hex('c',128));
        var r = SchemataValidator.validateNote(event);
        assertFalse(r.valid());
        assertFalse(r.warnings().isEmpty());
    }

    @Test void getSchema() {
        assertNotNull(SchemataValidator.getSchema("kind1Schema"));
        assertNull(SchemataValidator.getSchema("nonexistent"));
    }
}
