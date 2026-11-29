package kz.agromarket.analytics.persistence;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FarmerSalesRepository extends JpaRepository<FarmerSalesEntity, Long> {

    Optional<FarmerSalesEntity> findByFarmerIdAndSaleDateAndProductName(Long farmerId, LocalDate saleDate,
                                                                        String productName);

    /** Фермердің барлық сатылымы (дашбордтағы жалпы сандар мен топ өнімдер үшін) */
    List<FarmerSalesEntity> findByFarmerIdOrderBySaleDate(Long farmerId);
}
