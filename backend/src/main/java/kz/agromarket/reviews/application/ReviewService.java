package kz.agromarket.reviews.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import kz.agromarket.auth.persistence.FarmerProfileEntity;
import kz.agromarket.auth.persistence.FarmerProfileRepository;
import kz.agromarket.common.DomainException;
import kz.agromarket.common.EventBus;
import kz.agromarket.orders.DeliveryStatus;
import kz.agromarket.orders.persistence.SubOrderEntity;
import kz.agromarket.orders.persistence.SubOrderRepository;
import kz.agromarket.reviews.persistence.ReviewEntity;
import kz.agromarket.reviews.persistence.ReviewRepository;
import kz.agromarket.reviews.web.ReviewDtos.FarmerPublicResponse;
import kz.agromarket.reviews.web.ReviewDtos.ReviewRequest;
import kz.agromarket.reviews.web.ReviewDtos.ReviewResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US-13: пікірлер.
 * Ережелер: тек өз тапсырысына, тек жеткізілгеннен кейін, бір ішкі тапсырысқа — бір рет.
 * Пікірден кейін фермер рейтингі (орташа баға) қайта есептеледі.
 */
@Service
@Transactional
public class ReviewService {

    private final ReviewRepository reviews;
    private final SubOrderRepository subOrders;
    private final FarmerProfileRepository farmers;
    private final EventBus eventBus;

    public ReviewService(ReviewRepository reviews, SubOrderRepository subOrders, FarmerProfileRepository farmers,
                         EventBus eventBus) {
        this.reviews = reviews;
        this.subOrders = subOrders;
        this.farmers = farmers;
        this.eventBus = eventBus;
    }

    public ReviewResponse create(Long buyerId, ReviewRequest request) {
        SubOrderEntity subOrder = subOrders.findById(request.subOrderId())
                .filter(s -> s.getOrder().getBuyer().getId().equals(buyerId))
                .orElseThrow(() -> new DomainException("NOT_FOUND", "Тапсырыс табылмады", 404));
        if (subOrder.getDeliveryStatus() != DeliveryStatus.DELIVERED) {
            throw new DomainException("NOT_DELIVERED", "Пікірді тапсырыс жеткізілгеннен кейін ғана қалдыруға болады", 409);
        }
        if (reviews.existsBySubOrderId(subOrder.getId())) {
            throw new DomainException("ALREADY_REVIEWED", "Бұл тапсырысқа пікір бұрын қалдырылған", 409);
        }

        String comment = request.comment() == null || request.comment().isBlank() ? null : request.comment().trim();
        ReviewEntity review = reviews.save(new ReviewEntity(subOrder, request.rating(), comment));

        FarmerProfileEntity farmer = subOrder.getFarmer();
        Double average = reviews.averageRating(farmer.getId());
        if (average != null) {
            farmer.updateRating(BigDecimal.valueOf(average).setScale(1, RoundingMode.HALF_UP));
        }
        eventBus.publish(new ReviewCreatedEvent(review)); // Observer: фермерге хабарлама
        return ReviewResponse.of(review);
    }

    @Transactional(readOnly = true)
    public FarmerPublicResponse farmer(Long farmerId) {
        FarmerProfileEntity farmer = farmers.findById(farmerId)
                .filter(FarmerProfileEntity::isVerified)
                .orElseThrow(() -> new DomainException("NOT_FOUND", "Фермер табылмады", 404));
        return FarmerPublicResponse.of(farmer, reviews.findByFarmerIdOrderByIdDesc(farmerId).size());
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> ofFarmer(Long farmerId) {
        return reviews.findByFarmerIdOrderByIdDesc(farmerId).stream().map(ReviewResponse::of).toList();
    }
}
