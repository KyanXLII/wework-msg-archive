package org.dromara.wework.repository;

import org.dromara.wework.entity.SyncCheckpoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface SyncCheckpointRepository extends JpaRepository<SyncCheckpoint, Integer> {
    
    Optional<SyncCheckpoint> findByName(String name);
}