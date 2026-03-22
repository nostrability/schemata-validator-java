package nostrability.schemata.validator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.*;
import nostrability.schemata.Schemata;
import java.util.*;
import java.util.stream.Collectors;

public final class SchemataValidator {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public record ValidationError(String instancePath, String keyword, String message, String schemaPath) {}
    public record ValidationResult(boolean valid, List<ValidationError> errors, List<ValidationError> warnings) {}
    public enum Subject { RELAY, CLIENT;
        public String toString() { return name().toLowerCase(); }
    }

    public static ValidationResult validate(String schemaJson, String dataJson) {
        try {
            JsonNode schemaNode = MAPPER.readTree(schemaJson);
            JsonNode dataNode = MAPPER.readTree(dataJson);
            stripNestedIds(schemaNode, 0);
            JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7);
            JsonSchema schema = factory.getSchema(schemaNode);
            Set<com.networknt.schema.ValidationMessage> msgs = schema.validate(dataNode);
            if (msgs.isEmpty()) return new ValidationResult(true, List.of(), List.of());
            List<ValidationError> errors = msgs.stream()
                .map(m -> new ValidationError(m.getInstanceLocation().toString(), m.getType(), m.getMessage(), m.getSchemaLocation().toString()))
                .collect(Collectors.toList());
            return new ValidationResult(false, errors, List.of());
        } catch (Exception e) {
            return new ValidationResult(false, List.of(new ValidationError("", "compilation", e.getMessage(), "")), List.of());
        }
    }

    public static ValidationResult validateNote(String eventJson) {
        try {
            JsonNode event = MAPPER.readTree(eventJson);
            if (!event.has("kind") || !event.get("kind").isNumber())
                return new ValidationResult(false, List.of(new ValidationError("", "note", "Event missing 'kind' field", "")), List.of());
            int kind = event.get("kind").intValue();
            String schema = Schemata.get("kind" + kind + "Schema");
            if (schema == null)
                return new ValidationResult(false, List.of(), List.of(new ValidationError("", "note", "No schema found for kind " + kind, "")));
            return validate(schema, eventJson);
        } catch (Exception e) {
            return new ValidationResult(false, List.of(new ValidationError("", "note", e.getMessage(), "")), List.of());
        }
    }

    public static ValidationResult validateNip11(String docJson) {
        String schema = Schemata.get("nip11Schema");
        if (schema == null) return new ValidationResult(false, List.of(new ValidationError("", "nip11", "nip11Schema not found", "")), List.of());
        return validate(schema, docJson);
    }

    public static ValidationResult validateMessage(String msgJson, Subject subject, String slug) {
        String cap = slug.substring(0, 1).toUpperCase() + slug.substring(1).toLowerCase();
        String key = subject + cap + "Schema";
        String schema = Schemata.get(key);
        if (schema == null) return new ValidationResult(false, List.of(), List.of(new ValidationError("", "message", "No schema found for " + subject + " " + slug, "")));
        return validate(schema, msgJson);
    }

    public static String getSchema(String key) { return Schemata.get(key); }

    private static void stripNestedIds(JsonNode node, int depth) {
        if (node.isObject()) {
            var obj = (com.fasterxml.jackson.databind.node.ObjectNode) node;
            if (depth > 0) { obj.remove("$id"); obj.remove("$schema"); }
            node.fields().forEachRemaining(e -> stripNestedIds(e.getValue(), depth + 1));
        } else if (node.isArray()) {
            node.forEach(n -> stripNestedIds(n, depth + 1));
        }
    }
}
