package by.bsu.bioinfo.job.service;

import by.bsu.bioinfo.contracts.DatasetRef;
import by.bsu.bioinfo.job.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
public class DatasetResolver {

    private final RestClient fileServiceClient;

    public DatasetResolver(RestClient fileServiceClient) {
        this.fileServiceClient = fileServiceClient;
    }

    public DatasetRef resolve(UUID userId, UUID datasetId) {
        try {
            return fileServiceClient.get()
                    .uri("/internal/datasets/{id}?userId={userId}", datasetId, userId)
                    .retrieve()
                    .body(DatasetRef.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Набор данных не найден или недоступен");
        } catch (ResourceAccessException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Сервис файлов недоступен, повторите позже");
        }
    }
}
