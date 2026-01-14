package com.example.songservice.controller;

import com.example.songservice.dto.DeleteResponseDto;
import com.example.songservice.dto.SongCreateDto;
import com.example.songservice.dto.SongDto;
import com.example.songservice.dto.SongIdResponseDto;
import com.example.songservice.service.SongService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/songs")
@RequiredArgsConstructor
public class SongController {

    private final SongService songService;

    @PostMapping(produces = "application/json")
    public ResponseEntity<SongIdResponseDto> createSong(@Valid @RequestBody SongCreateDto songCreateDto) {
        return ResponseEntity.ok(songService.createSong(songCreateDto));
    }

    @GetMapping(value = "/{id}", produces = "application/json")
    public ResponseEntity<SongDto> getSong(@PathVariable String id) {
        return ResponseEntity.ok(songService.getSong(id));
    }

    @DeleteMapping(produces = "application/json")
    public ResponseEntity<DeleteResponseDto> deleteSongs(@RequestParam String id) {
        return ResponseEntity.ok(songService.deleteSongs(id));
    }
}
