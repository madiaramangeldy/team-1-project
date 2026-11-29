package kz.agromarket.orders.persistence;

import java.util.List;
import kz.agromarket.delivery.DeliveryMethod;
import kz.agromarket.orders.DeliveryStatus;
import kz.agromarket.orders.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SubOrderRepository extends JpaRepository<SubOrderEntity, Long> {

    /** US-11: фермерге келген тапсырыстар (тек өз бөлігі) */
    List<SubOrderEntity> findByFarmerIdAndOrderStatusInOrderByIdDesc(Long farmerId, List<Order.Status> statuses);

    /** US-14: курьерлер ала алатын тапсырыстар — төленген/қолма-қол, курьерсіз, өзі алып кету емес */
    @Query("""
            select s from SubOrderEntity s
            where s.courier is null and s.deliveryStatus = :status
              and s.order.status in :orderStatuses and s.order.deliveryMethod <> :pickup
            order by s.id
            """)
    List<SubOrderEntity> availableForCouriers(@Param("status") DeliveryStatus status,
                                              @Param("orderStatuses") List<Order.Status> orderStatuses,
                                              @Param("pickup") DeliveryMethod pickup);

    /** US-14: курьер тек өзіне тағайындалған тапсырыстарды көреді */
    List<SubOrderEntity> findByCourierIdOrderByIdDesc(Long courierId);
}
