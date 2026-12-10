package com.shopora.order.repository;

import com.shopora.order.model.Order;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, String> {

  @Query(
      """
      select distinct o
      from Order o
      left join fetch o.items
      where o.id = :id
      """)
  Optional<Order> findByIdFetchItems(@Param("id") String id);

  @Query(
      """
      select distinct o
      from Order o
      left join fetch o.items
      where o.id = :id and o.userId = :userId
      """)
  Optional<Order> findOwnedOrder(@Param("id") String id, @Param("userId") String userId);

  @Query(
      """
      select distinct o
      from Order o
      left join fetch o.items
      where o.userId = :userId
      order by o.createdAt desc
      """)
  List<Order> findAllByUserIdFetchItems(@Param("userId") String userId);

  Optional<Order> findByIdAndUserId(String id, String userId);

  @Query(
      """
      select count(o)
      from Order o
      left join o.items i
      where o.userId = :userId
      and o.paymentStatus = 'SUCCESS'
      and i.productId = :productId
      """)
  Long countPurchasedOrders(@Param("userId") String userId, @Param("productId") String productId);
}
