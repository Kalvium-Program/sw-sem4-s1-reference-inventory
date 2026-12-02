package app.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "purchase_requests")
public class PurchaseRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(nullable = false)
    private int quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequestStatus status = RequestStatus.PENDING;

    @Column(nullable = false, length = 300)
    private String reason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requested_by")
    private User requestedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decided_by")
    private User decidedBy;

    @Column(name = "decision_note", length = 300)
    private String decisionNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "received_at")
    private Instant receivedAt;

    protected PurchaseRequest() {}

    public PurchaseRequest(Product product, int quantity, String reason, User requestedBy) {
        this.product = product;
        this.quantity = quantity;
        this.reason = reason;
        this.requestedBy = requestedBy;
    }

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public int getQuantity() { return quantity; }
    public RequestStatus getStatus() { return status; }
    public String getReason() { return reason; }
    public User getRequestedBy() { return requestedBy; }
    public User getDecidedBy() { return decidedBy; }
    public String getDecisionNote() { return decisionNote; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getDecidedAt() { return decidedAt; }
    public Instant getReceivedAt() { return receivedAt; }

    public void approve(User manager, String note) {
        this.status = RequestStatus.APPROVED;
        this.decidedBy = manager;
        this.decisionNote = note;
        this.decidedAt = Instant.now();
    }

    public void reject(User manager, String note) {
        this.status = RequestStatus.REJECTED;
        this.decidedBy = manager;
        this.decisionNote = note;
        this.decidedAt = Instant.now();
    }

    public void markReceived() {
        this.status = RequestStatus.RECEIVED;
        this.receivedAt = Instant.now();
    }

    public void cancel() { this.status = RequestStatus.CANCELLED; }
}
