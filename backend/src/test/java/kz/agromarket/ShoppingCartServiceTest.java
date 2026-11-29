package kz.agromarket;

import static kz.agromarket.JpaFixtures.approvedFarmer;
import static kz.agromarket.JpaFixtures.kg;
import static kz.agromarket.JpaFixtures.product;
import static kz.agromarket.JpaFixtures.user;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import kz.agromarket.auth.Role;
import kz.agromarket.auth.persistence.FarmerProfileEntity;
import kz.agromarket.auth.persistence.UserRepository;
import kz.agromarket.cart.application.ShoppingCartService;
import kz.agromarket.cart.persistence.CartEntity;
import kz.agromarket.cart.persistence.CartRepository;
import kz.agromarket.cart.web.CartDtos.CartResponse;
import kz.agromarket.catalog.persistence.ProductEntity;
import kz.agromarket.catalog.persistence.ProductRepository;
import kz.agromarket.catalog.persistence.RegionEntity;
import kz.agromarket.common.DomainException;
import kz.agromarket.pricing.PricingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("US-05, US-06. Себет (дерекқор нұсқасы)")
class ShoppingCartServiceTest {

    private final CartRepository carts = mock(CartRepository.class);
    private final ProductRepository products = mock(ProductRepository.class);
    private final ShoppingCartService service = new ShoppingCartService(carts, mock(UserRepository.class),
            products, new PricingService());

    private final ProductEntity potato = product(30, approvedFarmer(1, "Айдар", "Алматы облысы"), "Картоп", 250, 100);

    ShoppingCartServiceTest() {
        potato.setDiscounts(BigDecimal.valueOf(8), null, null, null);
        when(carts.findByBuyerId(1L)).thenReturn(Optional.of(new CartEntity(user(1, "cafe@mail.kz", Role.BUYER))));
        when(products.findById(30L)).thenReturn(Optional.of(potato));
    }

    @Test
    @DisplayName("US-05: бір өнімді екі рет қосса, салмақ қосылады")
    void addTwiceSumsQuantity() {
        service.add(1L, 30L, kg(10));
        CartResponse cart = service.add(1L, 30L, kg(5));

        assertEquals(1, cart.lines().size());
        assertEquals(0, kg(15).compareTo(cart.lines().get(0).quantityKg()));
        assertEquals(new BigDecimal("3750.00"), cart.total()); // 15 × 250, 50 кг-ға жетпеді — жеңілдік жоқ
    }

    @Test
    @DisplayName("US-06: 50 кг-нан бастап себетте көтерме жеңілдік көрінеді")
    void wholesaleDiscountInCart() {
        CartResponse cart = service.add(1L, 30L, kg(60)); // 15 000 − 8% = 13 800

        assertEquals(new BigDecimal("15000.00"), cart.lines().get(0).basePrice());
        assertEquals(new BigDecimal("13800.00"), cart.total());
        assertEquals(1, cart.lines().get(0).discounts().size());
    }

    @Test
    @DisplayName("US-05: қоймадағыдан көп қосуға болмайды — 409")
    void cannotExceedStock() {
        DomainException e = assertThrows(DomainException.class, () -> service.add(1L, 30L, kg(101)));
        assertEquals(409, e.getStatus());
    }

    @Test
    @DisplayName("US-05: верификациядан өтпеген фермердің өнімін қосуға болмайды")
    void unverifiedFarmerProductHidden() {
        FarmerProfileEntity pending = new FarmerProfileEntity(user(5, "asqar@farm.kz", Role.FARMER),
                new RegionEntity("Шымкент"), "Асқар");
        when(products.findById(40L)).thenReturn(Optional.of(product(40, pending, "Қауын", 300, 100)));

        DomainException e = assertThrows(DomainException.class, () -> service.add(1L, 40L, kg(10)));
        assertEquals(404, e.getStatus());
    }
}
