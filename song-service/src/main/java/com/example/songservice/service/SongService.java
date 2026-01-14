package com.example.songservice.service;

import com.example.songservice.dto.DeleteResponseDto;
import com.example.songservice.dto.SongCreateDto;
import com.example.songservice.dto.SongDto;
import com.example.songservice.dto.SongIdResponseDto;
import com.example.songservice.entity.SongEntity;
import com.example.songservice.exception.SongNotFoundException;
import com.example.songservice.repository.SongRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SongService {

    private static final int ID_MAX_LENGTH = 200;
    private static final String ID_ERROR_FOR_GET = "Invalid value '%s' for ID. Must be a positive integer";
    private static final String ID_ERROR_FOR_DELETE = "Invalid ID format: '%s'. Only positive integers are allowed";

    private final SongRepository songRepository;

    @Transactional
    public SongIdResponseDto createSong(SongCreateDto songCreateDto) {
        if (songRepository.existsById(songCreateDto.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Metadata for resource ID=" + songCreateDto.getId() + " already exists");
        }

        var songEntity = new SongEntity();
        songEntity.setId(songCreateDto.getId());
        songEntity.setName(songCreateDto.getName());
        songEntity.setArtist(songCreateDto.getArtist());
        songEntity.setAlbum(songCreateDto.getAlbum());
        songEntity.setDuration(songCreateDto.getDuration());
        songEntity.setYear(songCreateDto.getYear());

        var savedEntity = songRepository.save(songEntity);

        return new SongIdResponseDto(savedEntity.getId());
    }

    public SongDto getSong(String id) {
        var songEntity = songRepository.findById(validateAndParseId(id))
                .orElseThrow(() -> new SongNotFoundException("Song metadata for ID=" + id + " not found"));

        return convertToDto(songEntity);
    }

    @Transactional
    public DeleteResponseDto deleteSongs(String id) {
        validateCsvLength(id);
        var ids = validateAndParseIds(id);

        if (ids.isEmpty()) {
            return new DeleteResponseDto(new ArrayList<>());
        }

        var existingIds = songRepository.findExistingIds(ids);

        if (!existingIds.isEmpty()) {
            songRepository.deleteByIds(existingIds);
        }

        return new DeleteResponseDto(existingIds);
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

    private SongDto convertToDto(SongEntity entity) {
        return new SongDto(
                entity.getId(),
                entity.getName(),
                entity.getArtist(),
                entity.getAlbum(),
                entity.getDuration(),
                entity.getYear()
        );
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