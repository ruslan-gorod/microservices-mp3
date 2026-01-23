package com.example.resourceservice.service;

import com.example.resourceservice.dto.DeleteResponseDto;
import com.example.resourceservice.dto.ResourceIdResponseDto;
import com.example.resourceservice.entity.ResourceEntity;
import com.example.resourceservice.exception.ResourceNotFoundException;
import com.example.resourceservice.repository.ResourceRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ResourceService {

    private static final int ID_MAX_LENGTH = 200;
    private static final String ID_ERROR_FOR_GET = "Invalid value '%s' for ID. Must be a positive integer";
    private static final String ID_ERROR_FOR_DELETE = "Invalid ID format: '%s'. Only positive integers are allowed";

    private final ResourceRepository resourceRepository;
    private final MetadataExtractor metadataExtractor;
    private final WebClient webClient;

    @Value("${song.service.name}")
    private String songServiceName;

    public ResourceService(ResourceRepository resourceRepository,
                           MetadataExtractor metadataExtractor,
                           WebClient.Builder webClientBuilder) {
        this.resourceRepository = resourceRepository;
        this.metadataExtractor = metadataExtractor;
        this.webClient = webClientBuilder.build();
    }

    @Transactional
    public ResourceIdResponseDto uploadResource(byte[] mp3Data, String contentType) {
        validateContentType(contentType);
        if (mp3Data == null || mp3Data.length == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "MP3 data cannot be empty");
        }

        if (mp3Data.length < 3 ||
                !(mp3Data[0] == 0x49 && mp3Data[1] == 0x44 && mp3Data[2] == 0x33) &&
                        !(mp3Data[0] == 0xFF && (mp3Data[1] & 0xE0) == 0xE0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid MP3 file");
        }

        var resource = new ResourceEntity();
        resource.setMp3Data(mp3Data);
        resource.setFileSize((long) mp3Data.length);

        var savedResource = resourceRepository.save(resource);

        try {
            var metadata = metadataExtractor.extractMetadata(mp3Data);
            metadata.put("id", savedResource.getId());

            webClient.post()
                    .uri("http://" + songServiceName + "/songs")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(metadata)
                    .retrieve()
                    .onStatus(status -> status == HttpStatus.CONFLICT,
                            response -> {
                                resourceRepository.delete(savedResource);
                                return response.bodyToMono(String.class)
                                        .map(body -> new ResponseStatusException(HttpStatus.CONFLICT,
                                                "Metadata already exists for this resource"));
                            })
                    .bodyToMono(Map.class)
                    .block();

        } catch (Exception e) {
            resourceRepository.delete(savedResource);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to create song metadata: " + e.getMessage());
        }

        return new ResourceIdResponseDto(savedResource.getId());
    }

    public byte[] getResource(String id) {
        var resource = resourceRepository.findById(validateAndParseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID=" + id + " not found"));

        return resource.getMp3Data();
    }

    @Transactional
    public DeleteResponseDto deleteResources(String id) {
        validateCsvLength(id);
        var ids = validateAndParseIds(id);

        if (ids.isEmpty()) {
            return new DeleteResponseDto(new ArrayList<>());
        }

        var existingIds = resourceRepository.findExistingIds(ids);

        try {
            webClient.delete()
                    .uri("http://" + songServiceName + "/songs?id=" +
                            existingIds.stream()
                                    .map(String::valueOf)
                                    .collect(Collectors.joining(",")))
                    .retrieve()
                    .bodyToMono(Void.class)
                    .block();
        } catch (Exception e) {
            System.err.println("Failed to delete from Song Service: " + e.getMessage());
        }

        if (!existingIds.isEmpty()) {
            resourceRepository.deleteByIds(existingIds);
        }

        return new DeleteResponseDto(existingIds);
    }

    private void validateContentType(String contentType) {
        if (contentType == null || !contentType.toLowerCase().startsWith("audio/mpeg")) {
            var receivedType = contentType != null ? contentType : "unknown";
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid file format: " + receivedType + ". Only MP3 files are allowed");
        }
    }

    private void validateCsvLength(String id) {
        if (id.length() >= ID_MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "CSV string is too long: received " + id.length()
                            + " characters, maximum allowed is " + ID_MAX_LENGTH);
        }
    }

    private List<Long> validateAndParseIds(String id) {
        var ids = parseCsvIds(id);
        if (ids.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IDs list cannot be empty");
        }

        if (ids.stream().anyMatch(i -> i == null || i <= 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "IDs must be positive integers");
        }

        var uniqueIds = new HashSet<>(ids);
        if (uniqueIds.size() != ids.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Duplicate IDs are not allowed");
        }
        return ids;
    }

    private Long validateAndParseId(String id) {
        return parseId(id, ID_ERROR_FOR_GET);
    }

    private Long parseId(String id, String errorMessageFormat) {
        try {
            var parsedId = Long.parseLong(id);
            if (parsedId <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        String.format(errorMessageFormat, id));
            }
            return parsedId;
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    String.format(errorMessageFormat, id));
        }
    }

    private List<Long> parseCsvIds(String csv) {
        if (csv == null || csv.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "CSV string cannot be empty");
        }

        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(s -> parseId(s, ID_ERROR_FOR_DELETE))
                .toList();
    }
}