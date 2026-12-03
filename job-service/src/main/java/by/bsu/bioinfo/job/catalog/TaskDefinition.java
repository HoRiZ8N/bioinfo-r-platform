package by.bsu.bioinfo.job.catalog;

import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public record TaskDefinition(
        String id,
        int order,
        String title,
        String summary,
        int timeoutSec,
        List<ParamDefinition> params,
        Set<String> sweepable,
        List<List<String>> requireOneOf,
        JsonNode manifest
) {

    public Optional<ParamDefinition> param(String name) {
        return params.stream().filter(p -> p.name().equals(name)).findFirst();
    }
}
