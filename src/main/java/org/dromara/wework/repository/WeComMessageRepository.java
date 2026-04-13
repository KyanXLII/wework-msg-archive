package org.dromara.wework.repository;

import org.dromara.wework.entity.WeComMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface WeComMessageRepository extends JpaRepository<WeComMessage, Long> {
    
    Optional<WeComMessage> findByMsgId(String msgId);
    
    List<WeComMessage> findBySeqGreaterThanOrderBySeqAsc(Long seq);
    
    boolean existsByMsgId(String msgId);
    
    long countByMsgType(String msgType);
    
    List<WeComMessage> findByMsgTimeBetween(Long startTime, Long endTime);
    
    List<WeComMessage> findByFromUserAndMsgType(String fromUser, String msgType);
    
    List<WeComMessage> findByRoomIdOrderByMsgTimeAsc(String roomId);
    
    @Query("SELECT MAX(m.seq) FROM WeComMessage m")
    Optional<Long> findMaxSeq();
}