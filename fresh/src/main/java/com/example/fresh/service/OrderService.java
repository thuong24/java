package com.example.fresh.service;

import com.example.fresh.dto.OrderDto;
import com.example.fresh.dto.OrderRequestDto;
import com.example.fresh.entity.Order;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OrderService {
    OrderDto getOrderById(Integer id);
    List<OrderDto> getOrdersByUserId(Long userId);
    OrderDto updateOrder(Integer id, OrderDto orderDto);
    void cancelOrder(Integer id);
    OrderDto createOrder(Long cartId, OrderRequestDto orderRequestDto);
    Page<OrderDto> getAllOrders(Pageable pageable);
    OrderDto updateOrderStatus(Integer id, Order.Status status);
}