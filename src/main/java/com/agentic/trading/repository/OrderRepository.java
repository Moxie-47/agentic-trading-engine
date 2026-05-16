package com.agentic.trading.repository;

import com.agentic.trading.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findBySymbolOrderByPlacedAtDesc(String symbol);
    List<Order> findByStatusOrderByPlacedAtDesc(String status);
}
