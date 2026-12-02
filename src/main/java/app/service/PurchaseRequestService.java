package app.service;

import app.dto.*;
import app.exception.ConflictException;
import app.exception.ForbiddenActionException;
import app.exception.NotFoundException;
import app.model.*;
import app.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The approval workflow: STAFF raises, MANAGER decides, then goods are received and stock is updated. */
@Service
public class PurchaseRequestService {
    private static final Logger log = LoggerFactory.getLogger(PurchaseRequestService.class);

    private final PurchaseRequestRepository requests;
    private final ProductRepository products;
    private final StockMovementRepository movements;
    private final UserRepository users;

    public PurchaseRequestService(PurchaseRequestRepository requests, ProductRepository products,
                                  StockMovementRepository movements, UserRepository users) {
        this.requests = requests;
        this.products = products;
        this.movements = movements;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public PageResponse<PurchaseRequestResponse> list(RequestStatus status, boolean mineOnly, String username, Pageable pageable) {
        Page<PurchaseRequest> page;
        if (mineOnly) {
            page = requests.findByUserWithDetails(user(username).getId(), pageable);
        } else if (status != null) {
            page = requests.findByStatusWithDetails(status, pageable);
        } else {
            page = requests.findAllWithDetails(pageable);
        }
        return PageResponse.of(page.map(PurchaseRequestResponse::of));
    }

    @Transactional(readOnly = true)
    public PurchaseRequestResponse get(Long id, String username, boolean canSeeAll) {
        PurchaseRequest r = find(id);
        if (!canSeeAll && !r.getRequestedBy().getUsername().equals(username)) {
            throw new ForbiddenActionException("You can only view your own requests");
        }
        return PurchaseRequestResponse.of(r);
    }

    @Transactional
    public PurchaseRequestResponse create(PurchaseRequestCreate c, String username) {
        Product p = products.findById(c.productId()).orElseThrow(() -> new NotFoundException("Product", c.productId()));
        if (!p.isActive()) throw new ConflictException("This product is no longer active");
        PurchaseRequest r = requests.save(new PurchaseRequest(p, c.quantity(), c.reason(), user(username)));
        log.info("Purchase request {} created by {}", r.getId(), username);
        return PurchaseRequestResponse.of(r);
    }

    @Transactional
    public PurchaseRequestResponse approve(Long id, String note, String username) {
        PurchaseRequest r = decidable(id, username);
        r.approve(user(username), note);
        log.info("Purchase request {} approved by {}", id, username);
        return PurchaseRequestResponse.of(r);
    }

    @Transactional
    public PurchaseRequestResponse reject(Long id, String note, String username) {
        PurchaseRequest r = decidable(id, username);
        r.reject(user(username), note);
        log.info("Purchase request {} rejected by {}", id, username);
        return PurchaseRequestResponse.of(r);
    }

    @Transactional
    public PurchaseRequestResponse cancel(Long id, String username) {
        PurchaseRequest r = findForUpdate(id);
        if (!r.getRequestedBy().getUsername().equals(username)) {
            throw new ForbiddenActionException("You can cancel only your own requests");
        }
        if (r.getStatus() != RequestStatus.PENDING) {
            throw new ConflictException("Only a PENDING request can be cancelled. This one is " + r.getStatus() + ".");
        }
        r.cancel();
        return PurchaseRequestResponse.of(r);
    }

    /** Receives the goods: request status, product stock and the movement record change in ONE transaction. */
    @Transactional
    public PurchaseRequestResponse receive(Long id, String username) {
        PurchaseRequest r = findForUpdate(id);   // row lock: a second parallel receive waits, then sees RECEIVED
        if (r.getStatus() != RequestStatus.APPROVED) {
            throw new ConflictException("Only an APPROVED request can be received. This one is " + r.getStatus() + ".");
        }
        Product p = products.findByIdForUpdate(r.getProduct().getId())
                .orElseThrow(() -> new NotFoundException("Product", r.getProduct().getId()));
        p.addStock(r.getQuantity());
        r.markReceived();
        movements.save(new StockMovement(p, MovementType.RECEIPT, r.getQuantity(), p.getStock(),
                "Goods received for request " + r.getId(), r.getId(), username));
        log.info("Request {} received by {}. Stock of {} is now {}", id, username, p.getSku(), p.getStock());
        return PurchaseRequestResponse.of(r);
    }

    private PurchaseRequest decidable(Long id, String username) {
        PurchaseRequest r = findForUpdate(id);   // row lock: parallel decisions run one after another
        if (r.getRequestedBy().getUsername().equals(username)) {
            throw new ForbiddenActionException("You cannot decide your own request");
        }
        if (r.getStatus() != RequestStatus.PENDING) {
            throw new ConflictException("Only a PENDING request can be decided. This one is " + r.getStatus() + ".");
        }
        return r;
    }

    private PurchaseRequest findForUpdate(Long id) {
        return requests.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException("Purchase request", id));
    }

    private PurchaseRequest find(Long id) {
        return requests.findById(id).orElseThrow(() -> new NotFoundException("Purchase request", id));
    }

    private User user(String username) {
        return users.findByUsername(username).orElseThrow(() -> new NotFoundException("User", username));
    }
}
