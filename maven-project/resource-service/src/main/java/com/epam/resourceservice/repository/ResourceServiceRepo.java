package com.epam.resourceservice.repository;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.epam.resourceservice.entity.ResourceEntity;

@Repository
public interface ResourceServiceRepo extends CrudRepository<ResourceEntity, Integer>{

}
