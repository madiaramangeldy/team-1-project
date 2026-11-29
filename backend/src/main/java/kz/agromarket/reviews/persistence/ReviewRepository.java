package kz.agromarket.reviews.persistence;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<ReviewEntity, Long> {

    boolean existsBySubOrderId(Long subOrderId);

    List<ReviewEntity> findByFarmerIdOrderByIdDesc(Long farmerId);

    /** Сатып алушының тапсырыстары: қай ішкі тапсырысқа пікір қалдырылған */
    List<ReviewEntity> findBySubOrderIdIn(Collection<Long> subOrderIds);

    /** Фермер рейтингі = барлық пікірлердің орташа бағасы */
    @Query("select avg(r.rating) from ReviewEntity r where r.farmer.id = :farmerId")
    Double averageRating(@Param("farmerId") Long farmerId);
}
