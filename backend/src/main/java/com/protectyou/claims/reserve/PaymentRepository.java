package com.protectyou.claims.reserve;

import java.util.List;

import com.protectyou.claims.common.AppendOnlyRepository;

/** Insert and read only: no update or delete methods by design. */
public interface PaymentRepository extends AppendOnlyRepository<Payment, Long> {

    List<Payment> findByClaimIdOrderByPaidDateAscIdAsc(Long claimId);
}
