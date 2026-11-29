package kz.agromarket.pricing;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import kz.agromarket.common.DomainException;

/**
 * US-06, US-07. Декораторлар тізбегін құрастырады:
 * BasePrice → WholesaleDiscount → SeasonalDiscount → PromoCodeDiscount
 */
public class PricingService {

    private final Map<String, PromoCode> promoCodes = new HashMap<>();

    public void addPromoCode(PromoCode promo) {
        promoCodes.put(promo.code().toUpperCase(), promo);
    }

    /** Промокод мәтін түрінде келеді — жадтағы промокодтар тізімінен тексеріледі */
    public PriceQuote quote(PricedProduct product, double quantityKg, String promoCode, LocalDate today) {
        return calculate(product, quantityKg, promoCode == null ? null : validatePromo(promoCode, today), today);
    }

    /**
     * Декораторлар тізбегін құрастыру — паттерннің негізгі жері.
     * Промокод алдын ала тексерілген (дерекқордан немесе жадтан); null болса — промокодсыз.
     */
    public PriceQuote calculate(PricedProduct product, double quantityKg, PromoCode promo, LocalDate today) {
        BasePrice base = new BasePrice(product.getPricePerKg(), quantityKg);
        PriceComponent price = base;

        if (product.wholesalePercent() > 0) {
            price = new WholesaleDiscount(price, quantityKg, product.wholesalePercent());
        }
        if (product.seasonalOffer() != null) {
            price = new SeasonalDiscount(price, product.seasonalOffer(), today);
        }
        if (promo != null) {
            price = new PromoCodeDiscount(price, promo);
        }

        return new PriceQuote(base.calculate(), price.calculate(), price.breakdown());
    }

    public PriceQuote quote(PricedProduct product, double quantityKg) {
        return quote(product, quantityKg, null, LocalDate.now());
    }

    public PromoCode validatePromo(String code, LocalDate today) {
        PromoCode promo = promoCodes.get(code.toUpperCase());
        if (promo == null) {
            throw new DomainException("PROMO_INVALID", "«" + code + "» промокоды табылмады");
        }
        if (today.isAfter(promo.validUntil())) {
            throw new DomainException("PROMO_EXPIRED", "«" + code + "» промокодының мерзімі өтіп кеткен");
        }
        return promo;
    }
}
