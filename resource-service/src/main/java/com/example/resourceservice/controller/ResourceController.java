package com.example.resourceservice.controller;

import com.example.resourceservice.dto.DeleteResponseDto;
import com.example.resourceservice.dto.ResourceIdResponseDto;
import com.example.resourceservice.service.ResourceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/resources")
@RequiredArgsConstructor
public class ResourceController {

    public static final int ID_MAX_LENGTH = 200;
    private final ResourceService resourceService;

    @PostMapping(produces = "application/json")
    public ResponseEntity<ResourceIdResponseDto> uploadResource(
            @RequestBody byte[] data,
            @RequestHeader(value = "Content-Type", required = false) String contentType) {

        if (contentType == null || !contentType.toLowerCase().startsWith("audio/mpeg")) {
            var receivedType = contentType != null ? contentType : "unknown";
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid file format: " + receivedType + ". Only MP3 files are allowed");
        }

        return ResponseEntity.ok(resourceService.uploadResource(data));
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> getResource(@PathVariable String id) {
        var mp3Data = resourceService.getResource(id);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("audio/mpeg"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"resource_" + id + ".mp3\"")
                .body(mp3Data);
    }

    @DeleteMapping(produces = "application/json")
    public ResponseEntity<DeleteResponseDto> deleteResources(@RequestParam String id) {
        if (id.length() >= ID_MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "CSV string is too long: received " + id.length() + " characters, maximum allowed is 200");
        }

        var ids = resourceService.validateIds(id);
        return ResponseEntity.ok(resourceService.deleteResources(ids));
    }
}