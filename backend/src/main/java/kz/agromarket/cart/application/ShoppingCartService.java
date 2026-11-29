package kz.agromarket.cart.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import kz.agromarket.auth.persistence.UserRepository;
import kz.agromarket.cart.persistence.CartEntity;
import kz.agromarket.cart.persistence.CartRepository;
import kz.agromarket.cart.web.CartDtos.CartLine;
import kz.agromarket.cart.web.CartDtos.CartResponse;
import kz.agromarket.catalog.persistence.ProductEntity;
import kz.agromarket.catalog.persistence.ProductRepository;
import kz.agromarket.common.DomainException;
import kz.agromarket.common.Money;
import kz.agromarket.pricing.PriceQuote;
import kz.agromarket.pricing.PricingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-05 Себет — дерекқормен жұмыс істейтін нұсқа.
 *
 * Себет тек «қандай өнім, неше кг» дегенді сақтайды.
 * Бағаны өзі есептемейді — PricingService-ке (Decorator) береді (SOLID — S).
 */
@Service
@Transactional
public class ShoppingCartService {

    private final CartRepository carts;
    private final UserRepository users;
    private final ProductRepository products;
    private final PricingService pricing;

    public ShoppingCartService(CartRepository carts, UserRepository users, ProductRepository products,
                               PricingService pricing) {
        this.carts = carts;
        this.users = users;
        this.products = products;
        this.pricing = pricing;
    }

    public CartResponse view(Long buyerId) {
        return toResponse(cartOf(buyerId));
    }

    public CartResponse add(Long buyerId, Long productId, BigDecimal quantityKg) {
        ProductEntity product = products.findById(productId)
                .filter(p -> p.getFarmer().isVerified())
                .orElseThrow(() -> new DomainException("NOT_FOUND", "Өнім табылмады", 404));
        CartEntity cart = cartOf(buyerId);
        BigDecimal alreadyInCart = cart.getItems().entrySet().stream()
                .filter(e -> e.getKey().getId().equals(productId))
                .map(Map.Entry::getValue)
                .findFirst().orElse(BigDecimal.ZERO);
        assertInStock(product, alreadyInCart.add(quantityKg));

        cart.add(product, quantityKg);
        return toResponse(cart);
    }

    public CartResponse setQuantity(Long buyerId, Long productId, BigDecimal quantityKg) {
        CartEntity cart = cartOf(buyerId);
        ProductEntity product = cart.getItems().keySet().stream()
                .filter(p -> p.getId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new DomainException("NOT_FOUND", "Бұл өнім себетте жоқ", 404));
        assertInStock(product, quantityKg);

        cart.setQuantity(productId, quantityKg);
        return toResponse(cart);
    }

    public CartResponse remove(Long buyerId, Long productId) {
        CartEntity cart = cartOf(buyerId);
        cart.remove(productId);
        return toResponse(cart);
    }

    public void clear(Long buyerId) {
        cartOf(buyerId).clear();
    }

    // ---------- Көмекші әдістер ----------

    /** Себет алғаш рет керек болғанда жасалады (сатып алушыда әрқашан бір себет) */
    private CartEntity cartOf(Long buyerId) {
        return carts.findByBuyerId(buyerId)
                .orElseGet(() -> carts.save(new CartEntity(users.getReferenceById(buyerId))));
    }

    private static void assertInStock(ProductEntity product, BigDecimal quantityKg) {
        if (quantityKg.compareTo(product.getStockKg()) > 0) {
            throw new DomainException("OUT_OF_STOCK", "«" + product.getName() + "» қоймада жеткіліксіз: бар болғаны "
                    + product.getStockKg().stripTrailingZeros().toPlainString() + " кг", 409);
        }
    }

    private CartResponse toResponse(CartEntity cart) {
        LocalDate today = LocalDate.now();
        List<CartLine> lines = new ArrayList<>();
        cart.getItems().forEach((product, kg) -> {
            PriceQuote price = pricing.calculate(product, kg.doubleValue(), null, today); // Decorator
            lines.add(new CartLine(product.getId(), product.getName(), product.getCategory().getName(),
                    product.getPhotoUrl(), product.getFarmer().getFarmName(),
                    product.getPricePerKg(), kg, price.base(), price.total(), price.discounts()));
        });
        BigDecimal weight = lines.stream().map(CartLine::quantityKg).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal total = Money.round(lines.stream().map(CartLine::total).reduce(BigDecimal.ZERO, BigDecimal::add));
        return new CartResponse(lines, weight, total);
    }
}
