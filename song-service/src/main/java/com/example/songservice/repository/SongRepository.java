package com.example.songservice.repository;

import com.example.songservice.entity.SongEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SongRepository extends JpaRepository<SongEntity, Long> {

    boolean existsById(Long id);

    @Modifying
    @Query("DELETE FROM SongEntity s WHERE s.id IN :ids")
    int deleteByIds(@Param("ids") List<Long> ids);

    @Query("SELECT s.id FROM SongEntity s WHERE s.id IN :ids")
    List<Long> findExistingIds(@Param("ids") List<Long> ids);
}