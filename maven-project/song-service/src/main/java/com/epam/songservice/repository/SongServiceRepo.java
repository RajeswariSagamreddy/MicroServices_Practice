package com.epam.songservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.epam.songservice.entity.SongEntity;

@Repository
public interface SongServiceRepo extends JpaRepository<SongEntity, Integer>{

}
