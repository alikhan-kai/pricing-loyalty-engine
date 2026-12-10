package kz.kaspi.ledger.repository;

import kz.kaspi.ledger.entity.BonusAccount;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;

public interface BonusAccountRepository extends ReactiveCrudRepository<BonusAccount, Long> {
}
