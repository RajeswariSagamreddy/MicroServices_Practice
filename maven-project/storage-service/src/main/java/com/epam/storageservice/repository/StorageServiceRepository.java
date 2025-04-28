package com.epam.storageservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.epam.storageservice.entity.StorageEntity;

@Repository
public interface StorageServiceRepository extends JpaRepository<StorageEntity,Integer>{

	boolean existsByStorageType(String storageType);

}
