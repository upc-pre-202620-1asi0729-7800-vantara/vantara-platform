package com.vantara.platform.veterinaryandhealth.infrastructure.persistence.jpa.repositories;

import com.vantara.platform.veterinaryandhealth.infrastructure.persistence.jpa.entities.IotCarePersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IotCarePersistenceRepository extends JpaRepository<IotCarePersistenceEntity, Long> { }
