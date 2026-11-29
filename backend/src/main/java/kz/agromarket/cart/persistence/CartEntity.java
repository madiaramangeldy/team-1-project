package kz.agromarket.cart.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyJoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import kz.agromarket.auth.persistence.UserEntity;
import kz.agromarket.catalog.persistence.ProductEntity;

/**
 * US-05. `carts` кестесі (1 : 1 — әр сатып алушыда бір себет).
 *
 * Себеттегі өнімдер `cart_items` кестесінде: өнім → салмақ (кг).
 * Бұл M : N байланыс (себет ↔ өнім), бірақ cart_items-те бөлек id жоқ,
 * сондықтан оны бөлек Entity емес, Map ретінде сипаттаймыз (@ElementCollection).
 */
@Entity
@Table(name = "carts")
public class CartEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "buyer_id", nullable = false, unique = true)
    private UserEntity buyer;

    @ElementCollection
    @CollectionTable(name = "cart_items", joinColumns = @JoinColumn(name = "cart_id"))
    @MapKeyJoinColumn(name = "product_id")
    @Column(name = "quantity_kg", nullable = false, precision = 10, scale = 2)
    private Map<ProductEntity, BigDecimal> items = new LinkedHashMap<>();

    protected CartEntity() {
        // JPA үшін
    }

    public CartEntity(UserEntity buyer) {
        this.buyer = buyer;
    }

    /** Өнім себетте бар болса — салмақ қосылады, жоқ болса — жаңа жол */
    public void add(ProductEntity product, BigDecimal quantityKg) {
        find(product.getId()).ifPresentOrElse(
                existing -> items.put(existing, items.get(existing).add(quantityKg)),
                () -> items.put(product, quantityKg));
    }

    /** Салмақты жаңа мәнге ауыстыру. Өнім себетте болмаса — false */
    public boolean setQuantity(Long productId, BigDecimal quantityKg) {
        Optional<ProductEntity> product = find(productId);
        product.ifPresent(p -> items.put(p, quantityKg));
        return product.isPresent();
    }

    public void remove(Long productId) {
        find(productId).ifPresent(items::remove);
    }

    public void clear() {
        items.clear();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    // Өнімді id бойынша іздейміз (объектінің өзімен емес) — Hibernate proxy-лерімен қауіпсіз
    private Optional<ProductEntity> find(Long productId) {
        return items.keySet().stream().filter(p -> p.getId().equals(productId)).findFirst();
    }

    public Long getId() { return id; }
    public UserEntity getBuyer() { return buyer; }
    public Map<ProductEntity, BigDecimal> getItems() { return items; }
}
