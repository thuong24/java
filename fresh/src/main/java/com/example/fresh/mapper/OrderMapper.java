package com.example.fresh.mapper;

import com.example.fresh.dto.OrderDto;
import com.example.fresh.dto.OrderItemDto;
import com.example.fresh.entity.Order;
import com.example.fresh.entity.OrderItem;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class OrderMapper {

    public OrderDto toDto(Order order, List<OrderItem> orderItems) {
        OrderDto dto = new OrderDto();
        dto.setOrderId(order.getOrderId());
        dto.setUserId(order.getUser() != null ? order.getUser().getId() : null);
        dto.setMethod(order.getMethod().name());
        dto.setTotalAmount(order.getTotalAmount());
        dto.setStatus(order.getStatus() != null ? order.getStatus().getViName() : null);
        dto.setPaymentStatus(order.getPaymentStatus() != null ? order.getPaymentStatus().getViName() : null);
        dto.setShippingAddress(order.getShippingAddress());
        dto.setOrderNotes(order.getOrderNotes());
        dto.setCreatedAt(order.getCreatedAt());
        dto.setDeliveredAt(order.getDeliveredAt());
        if (orderItems != null) {
            dto.setOrderItems(orderItems.stream().map(this::toOrderItemDto).toList());
        }
        return dto;
    }

    public Order toEntity(OrderDto dto) {
        Order order = new Order();
        order.setOrderId(dto.getOrderId());
        order.setMethod(Order.Method.valueOf(dto.getMethod()));
        order.setTotalAmount(dto.getTotalAmount());
        order.setStatus(dto.getStatus() != null ? Order.Status.valueOf(dto.getStatus()) : Order.Status.Pending);
        order.setPaymentStatus(dto.getPaymentStatus() != null ? Order.PaymentStatus.valueOf(dto.getPaymentStatus()) : Order.PaymentStatus.Pending);
        order.setShippingAddress(dto.getShippingAddress());
        order.setOrderNotes(dto.getOrderNotes());
        order.setCreatedAt(dto.getCreatedAt());
        order.setDeliveredAt(dto.getDeliveredAt());
        return order;
    }

    public OrderItemDto toOrderItemDto(OrderItem orderItem) {
        OrderItemDto dto = new OrderItemDto();
        dto.setOrderItemId(orderItem.getOrderItemId());
        dto.setOrderId(orderItem.getOrder().getOrderId());
        dto.setProductId(orderItem.getProduct().getProductId());
        dto.setQuantity(orderItem.getQuantity());
        dto.setUnitPrice(orderItem.getUnitPrice());
        return dto;
    }

    public OrderItem toOrderItemEntity(OrderItemDto dto) {
        OrderItem orderItem = new OrderItem();
        orderItem.setOrderItemId(dto.getOrderItemId());
        orderItem.setQuantity(dto.getQuantity());
        orderItem.setUnitPrice(dto.getUnitPrice());
        return orderItem;
    }
}