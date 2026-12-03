package by.bsu.bioinfo.job.catalog;

import by.bsu.bioinfo.contracts.DatasetKind;
import tools.jackson.databind.JsonNode;

import java.util.List;

public record ParamDefinition(
        String name,
        String label,
        ParamType type,
        boolean required,
        JsonNode defaultValue,
        List<String> options,
        Double min,
        Double max,
        DatasetKind datasetKind
) {

    public enum ParamType {
        DNA,
        NUMBER,
        INTEGER,
        SELECT,
        MULTISELECT,
        STRING_LIST,
        ID_LIST,
        DATASET;

        public static ParamType of(String value) {
            return switch (value) {
                case "dna" -> DNA;
                case "number" -> NUMBER;
                case "integer" -> INTEGER;
                case "select" -> SELECT;
                case "multiselect" -> MULTISELECT;
                case "stringList" -> STRING_LIST;
                case "idList" -> ID_LIST;
                case "dataset" -> DATASET;
                default -> throw new IllegalArgumentException("Unknown parameter type: " + value);
            };
        }
    }
}
