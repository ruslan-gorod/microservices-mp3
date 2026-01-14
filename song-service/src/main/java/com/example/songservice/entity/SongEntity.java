package com.example.songservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "songs")
@Data
@NoArgsConstructor
public class SongEntity {

    @Id
    private Long id;

    @NotBlank
    @Size(min = 1, max = 100)
    @Column(nullable = false)
    private String name;

    @NotBlank
    @Size(min = 1, max = 100)
    @Column(nullable = false)
    private String artist;

    @NotBlank
    @Size(min = 1, max = 100)
    @Column(nullable = false)
    private String album;

    @Pattern(regexp = "^([0-5][0-9]):([0-5][0-9])$")
    @Column(nullable = false)
    private String duration;

    @Pattern(regexp = "^(19[0-9]{2}|20[0-9]{2})$")
    @Column(nullable = false, length = 4)
    private String year;

    @Column(name = "created_at", nullable = false)
    private java.time.LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = java.time.LocalDateTime.now();
    }
}
