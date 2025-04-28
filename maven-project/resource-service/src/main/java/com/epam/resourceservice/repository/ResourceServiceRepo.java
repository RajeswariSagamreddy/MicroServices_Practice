package com.epam.resourceservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.epam.resourceservice.entity.ResourceEntity;

@Repository
public interface ResourceServiceRepo extends JpaRepository<ResourceEntity, Integer>{

}
