package com.protectyou.claims.messaging;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageRepository extends JpaRepository<Message, Long> {

    /** Conversation on a claim, oldest first. */
    List<Message> findByClaimIdOrderByCreatedAtAscIdAsc(Long claimId);

    /** For the (later) outbound delivery worker. */
    List<Message> findByDirectionAndDeliveryStatusOrderByCreatedAtAsc(MessageDirection direction,
                                                                       DeliveryStatus deliveryStatus);
}
