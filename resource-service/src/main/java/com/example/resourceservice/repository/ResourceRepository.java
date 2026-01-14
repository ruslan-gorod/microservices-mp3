package com.example.resourceservice.repository;

import com.example.resourceservice.entity.ResourceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ResourceRepository extends JpaRepository<ResourceEntity, Long> {

    @Modifying
    @Query("DELETE FROM ResourceEntity r WHERE r.id IN :ids")
    int deleteByIds(@Param("ids") List<Long> ids);

    @Query("SELECT r.id FROM ResourceEntity r WHERE r.id IN :ids")
    List<Long> findExistingIds(@Param("ids") List<Long> ids);
}