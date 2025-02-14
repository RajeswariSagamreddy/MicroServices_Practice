package com.epam.songservice.repository;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.epam.songservice.entity.SongEntity;

@Repository
public interface SongServiceRepo extends CrudRepository<SongEntity, Integer>{

}
