package com.example.resourceservice.controller;

import com.example.resourceservice.dto.DeleteResponseDto;
import com.example.resourceservice.dto.ResourceIdResponseDto;
import com.example.resourceservice.service.ResourceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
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

@RestController
@RequestMapping("/resources")
@RequiredArgsConstructor
public class ResourceController {

    private final ResourceService resourceService;

    @PostMapping(consumes = "audio/mpeg", produces = "application/json")
    public ResponseEntity<ResourceIdResponseDto> uploadResource(
            @RequestBody byte[] data,
            @RequestHeader(value = "Content-Type", required = false) String contentType) {
        return ResponseEntity.ok(resourceService.uploadResource(data, contentType));
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> getResource(@PathVariable String id) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("audio/mpeg"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"resource_" + id + ".mp3\"")
                .body(resourceService.getResource(id));
    }

    @DeleteMapping(produces = "application/json")
    public ResponseEntity<DeleteResponseDto> deleteResources(@RequestParam String id) {
        return ResponseEntity.ok(resourceService.deleteResources(id));
    }
}