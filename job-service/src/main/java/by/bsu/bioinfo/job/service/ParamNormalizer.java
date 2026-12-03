package by.bsu.bioinfo.job.service;

import by.bsu.bioinfo.contracts.DatasetRef;
import by.bsu.bioinfo.job.catalog.ParamDefinition;
import by.bsu.bioinfo.job.catalog.TaskDefinition;
import by.bsu.bioinfo.job.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Component
public class ParamNormalizer {

    private static final Pattern DNA = Pattern.compile("^[ACGT]+$");
    private static final int MAX_DNA_LENGTH = 10_000;
    private static final int MAX_LIST_ITEMS = 1_000;
    private static final int MAX_ID_LIST_LENGTH = 20_000;

    public record Normalized(ObjectNode values, Map<String, DatasetRef> datasets) {
    }

    private final JsonMapper mapper;
    private final DatasetResolver datasetResolver;

    public ParamNormalizer(JsonMapper mapper, DatasetResolver datasetResolver) {
        this.mapper = mapper;
        this.datasetResolver = datasetResolver;
    }

    public Normalized normalize(UUID userId, TaskDefinition task, JsonNode input) {
        ObjectNode values = mapper.createObjectNode();
        Map<String, DatasetRef> datasets = new LinkedHashMap<>();
        for (ParamDefinition param : task.params()) {
            JsonNode raw = input == null ? null : input.get(param.name());
            if (isEmpty(raw) && param.type() != ParamDefinition.ParamType.DATASET) {
                raw = param.defaultValue();
            }
            if (isEmpty(raw)) {
                if (param.required()) {
                    throw invalid(param, "обязательный параметр");
                }
                continue;
            }
            if (param.type() == ParamDefinition.ParamType.DATASET) {
                DatasetRef ref = dataset(userId, param, raw);
                datasets.put(param.name(), ref);
                values.put(param.name(), ref.id().toString());
            } else {
                values.set(param.name(), convert(param, raw));
            }
        }
        checkRequireOneOf(task, values);
        return new Normalized(values, datasets);
    }

    private JsonNode convert(ParamDefinition param, JsonNode raw) {
        return switch (param.type()) {
            case DNA -> mapper.getNodeFactory().stringNode(dna(param, raw));
            case NUMBER -> mapper.getNodeFactory().numberNode(bounded(param, number(param, raw)));
            case INTEGER -> mapper.getNodeFactory().numberNode((int) bounded(param, integer(param, raw)));
            case SELECT -> mapper.getNodeFactory().stringNode(select(param, raw.asString()));
            case MULTISELECT -> multiselect(param, raw);
            case STRING_LIST -> stringList(param, raw);
            case ID_LIST -> mapper.getNodeFactory().stringNode(idList(param, raw));
            case DATASET -> throw new IllegalStateException();
        };
    }

    private String dna(ParamDefinition param, JsonNode raw) {
        String value = raw.asString().replaceAll("\\s", "").toUpperCase();
        if (!DNA.matcher(value).matches()) {
            throw invalid(param, "допустимы только символы A, C, G, T");
        }
        if (value.length() > MAX_DNA_LENGTH) {
            throw invalid(param, "длина не должна превышать " + MAX_DNA_LENGTH);
        }
        return value;
    }

    private double number(ParamDefinition param, JsonNode raw) {
        if (raw.isNumber()) {
            return raw.asDouble();
        }
        try {
            return Double.parseDouble(raw.asString().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw invalid(param, "ожидается число");
        }
    }

    private double integer(ParamDefinition param, JsonNode raw) {
        double value = number(param, raw);
        if (value != Math.rint(value)) {
            throw invalid(param, "ожидается целое число");
        }
        return value;
    }

    private double bounded(ParamDefinition param, double value) {
        if (param.min() != null && value < param.min()) {
            throw invalid(param, "значение должно быть не меньше " + format(param.min()));
        }
        if (param.max() != null && value > param.max()) {
            throw invalid(param, "значение должно быть не больше " + format(param.max()));
        }
        return value;
    }

    private String select(ParamDefinition param, String value) {
        if (!param.options().contains(value)) {
            throw invalid(param, "допустимые значения: " + String.join(", ", param.options()));
        }
        return value;
    }

    private ArrayNode multiselect(ParamDefinition param, JsonNode raw) {
        ArrayNode array = mapper.createArrayNode();
        new LinkedHashSet<>(items(raw)).stream().map(v -> select(param, v)).forEach(array::add);
        if (param.required() && array.isEmpty()) {
            throw invalid(param, "выберите хотя бы одно значение");
        }
        return array;
    }

    private ArrayNode stringList(ParamDefinition param, JsonNode raw) {
        List<String> items = items(raw);
        if (items.size() > MAX_LIST_ITEMS) {
            throw invalid(param, "не более " + MAX_LIST_ITEMS + " элементов");
        }
        ArrayNode array = mapper.createArrayNode();
        items.forEach(array::add);
        return array;
    }

    private String idList(ParamDefinition param, JsonNode raw) {
        String value = String.join(", ", items(raw));
        if (value.length() > MAX_ID_LIST_LENGTH) {
            throw invalid(param, "слишком длинный список");
        }
        return value;
    }

    private DatasetRef dataset(UUID userId, ParamDefinition param, JsonNode raw) {
        UUID id;
        try {
            id = UUID.fromString(raw.asString().trim());
        } catch (IllegalArgumentException e) {
            throw invalid(param, "некорректный идентификатор набора данных");
        }
        DatasetRef ref = datasetResolver.resolve(userId, id);
        if (param.datasetKind() != null && ref.kind() != param.datasetKind()) {
            throw invalid(param, "ожидается набор данных типа " + param.datasetKind());
        }
        return ref;
    }

    private void checkRequireOneOf(TaskDefinition task, ObjectNode values) {
        if (task.requireOneOf().isEmpty()) {
            return;
        }
        boolean satisfied = task.requireOneOf().stream().anyMatch(group -> group.stream().allMatch(values::has));
        if (!satisfied) {
            List<String> groups = task.requireOneOf().stream()
                    .map(group -> String.join(" + ", group.stream().map(n -> task.param(n).map(ParamDefinition::label).orElse(n)).toList()))
                    .toList();
            throw new ApiException(HttpStatus.BAD_REQUEST, "Заполните один из вариантов: " + String.join(" или ", groups));
        }
    }

    private List<String> items(JsonNode raw) {
        Stream<String> parts = raw.isArray()
                ? raw.valueStream().map(JsonNode::asString)
                : Arrays.stream(raw.asString().split("[\\r\\n]+"));
        return parts.flatMap(s -> raw.isArray() ? Stream.of(s) : Arrays.stream(s.split(",")))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    private static boolean isEmpty(JsonNode node) {
        return node == null
                || node.isNull()
                || node.isMissingNode()
                || (node.isString() && node.asString().isBlank())
                || (node.isArray() && node.isEmpty());
    }

    private static String format(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private static ApiException invalid(ParamDefinition param, String reason) {
        return new ApiException(HttpStatus.BAD_REQUEST, param.label() + ": " + reason);
    }
}
