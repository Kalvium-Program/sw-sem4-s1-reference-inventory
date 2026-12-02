package app.repository;

import app.model.PurchaseRequest;
import app.model.RequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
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

    long countByStatus(RequestStatus status);
}
