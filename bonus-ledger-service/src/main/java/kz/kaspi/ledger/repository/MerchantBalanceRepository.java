package kz.kaspi.ledger.repository;

import kz.kaspi.ledger.entity.MerchantBalance;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;

public interface MerchantBalanceRepository extends ReactiveCrudRepository<MerchantBalance, Long> {
}
