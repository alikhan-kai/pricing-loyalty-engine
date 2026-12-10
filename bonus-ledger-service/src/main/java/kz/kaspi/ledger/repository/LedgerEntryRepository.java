package kz.kaspi.ledger.repository;

import kz.kaspi.ledger.entity.LedgerEntry;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface LedgerEntryRepository extends ReactiveCrudRepository<LedgerEntry, Long> {

    Mono<Boolean> existsByTransactionId(UUID transactionId);

    Flux<LedgerEntry> findByTransactionId(UUID transactionId);
}
