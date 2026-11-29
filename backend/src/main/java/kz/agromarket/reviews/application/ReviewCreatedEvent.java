package kz.agromarket.reviews.application;

import kz.agromarket.reviews.persistence.ReviewEntity;

/** Observer оқиғасы: фермерге жаңа пікір қалдырылды (US-13) */
public record ReviewCreatedEvent(ReviewEntity review) {
}
