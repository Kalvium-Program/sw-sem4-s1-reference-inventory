package app.repository;

import app.model.PurchaseRequest;
import app.model.RequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PurchaseRequestRepository extends JpaRepository<PurchaseRequest, Long> {
    @Query(value = "select r from PurchaseRequest r join fetch r.product join fetch r.requestedBy",
            countQuery = "select count(r) from PurchaseRequest r")
    Page<PurchaseRequest> findAllWithDetails(Pageable pageable);

    @Query(value = "select r from PurchaseRequest r join fetch r.product join fetch r.requestedBy where r.status = :status",
            countQuery = "select count(r) from PurchaseRequest r where r.status = :status")
    Page<PurchaseRequest> findByStatusWithDetails(RequestStatus status, Pageable pageable);

    @Query(value = "select r from PurchaseRequest r join fetch r.product join fetch r.requestedBy where r.requestedBy.id = :userId",
            countQuery = "select count(r) from PurchaseRequest r where r.requestedBy.id = :userId")
    Page<PurchaseRequest> findByUserWithDetails(Long userId, Pageable pageable);

    /** Locks the row until the transaction ends, so parallel decisions on one request run one after another. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from PurchaseRequest r where r.id = :id")
    Optional<PurchaseRequest> findByIdForUpdate(Long id);

    boolean existsByProductIdAndStatusIn(Long productId, java.util.Collection<RequestStatus> statuses);

    long countByStatus(RequestStatus status);
}
