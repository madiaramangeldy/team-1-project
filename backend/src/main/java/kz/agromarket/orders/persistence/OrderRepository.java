package kz.agromarket.orders.persistence;

import java.util.List;
import kz.agromarket.orders.Order;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {

    /** Сатып алушының тапсырыстары, жаңалары бірінші */
    List<OrderEntity> findByBuyerIdOrderByIdDesc(Long buyerId);

    /** Курьерге: қолма-қол төлемді күтіп тұрған тапсырыстар */
    List<OrderEntity> findByStatusOrderByIdDesc(Order.Status status);
}
