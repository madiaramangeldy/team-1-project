package kz.agromarket.reviews.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import kz.agromarket.auth.persistence.FarmerProfileEntity;
import kz.agromarket.auth.persistence.UserEntity;
import kz.agromarket.orders.persistence.SubOrderEntity;

/**
 * US-13. `reviews` кестесі — сатып алушының фермерге пікірі.
 * sub_order_id UNIQUE: бір ішкі тапсырысқа бір ғана пікір (дерекқор деңгейінде де қорғалған).
 */
@Entity
@Table(name = "reviews")
public class ReviewEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sub_order_id", nullable = false, unique = true)
    private SubOrderEntity subOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "buyer_id", nullable = false)
    private UserEntity buyer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_id", nullable = false)
    private FarmerProfileEntity farmer;

    @Column(name = "rating", nullable = false)
    private short rating;

    @Column(name = "comment")
    private String comment;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected ReviewEntity() {
        // JPA үшін
    }

    public ReviewEntity(SubOrderEntity subOrder, int rating, String comment) {
        this.subOrder = subOrder;
        this.buyer = subOrder.getOrder().getBuyer();
        this.farmer = subOrder.getFarmer();
        this.rating = (short) rating;
        this.comment = comment;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public SubOrderEntity getSubOrder() { return subOrder; }
    public UserEntity getBuyer() { return buyer; }
    public FarmerProfileEntity getFarmer() { return farmer; }
    public int getRating() { return rating; }
    public String getComment() { return comment; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
