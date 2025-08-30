package com.example.fresh.service.impl;

import com.example.fresh.dto.CartDto;
import com.example.fresh.dto.OrderDto;
import com.example.fresh.dto.OrderItemDto;
import com.example.fresh.dto.OrderRequestDto;
import com.example.fresh.entity.Order;
import com.example.fresh.entity.OrderItem;
import com.example.fresh.entity.Product;
import com.example.fresh.entity.User;
import com.example.fresh.exception.InvalidOrderDataException;
import com.example.fresh.exception.OrderNotFoundException;
import com.example.fresh.exception.ProductNotFoundException;
import com.example.fresh.mapper.OrderMapper;
import com.example.fresh.repository.OrderItemRepository;
import com.example.fresh.repository.OrderRepository;
import com.example.fresh.repository.ProductRepository;
import com.example.fresh.repository.IUserRepository;
import com.example.fresh.service.CartService;
import com.example.fresh.service.OrderService;

import jakarta.transaction.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final IUserRepository IuserRepository;
    private final OrderMapper orderMapper;
    private final CartService cartService;

    public OrderServiceImpl(OrderRepository orderRepository, OrderItemRepository orderItemRepository,
                            ProductRepository productRepository, IUserRepository userRepository,
                            OrderMapper orderMapper, CartService cartService) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.IuserRepository = userRepository;
        this.orderMapper = orderMapper;
        this.cartService = cartService;
    }

    @Override
    @Transactional
    public OrderDto createOrder(Long cartId, OrderRequestDto orderRequestDto) {
        // Lấy giỏ hàng
        CartDto cart = cartService.getCartById(cartId);
        if (cart == null || cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new InvalidOrderDataException("Giỏ hàng trống hoặc không tồn tại");
        }

        // Tạo Order
        Order order = new Order();
        if (cart.getUserId() != null) {
            User user = IuserRepository.findById(cart.getUserId())
                    .orElseThrow(() -> new InvalidOrderDataException("Không tìm thấy người dùng với id: " + cart.getUserId()));
            order.setUser(user);
        }
        order.setMethod(Order.Method.valueOf(orderRequestDto.getMethod()));
        order.setTotalAmount(cart.getTotalPrice());
        order.setStatus(Order.Status.Pending);
        order.setPaymentStatus(Order.PaymentStatus.valueOf(orderRequestDto.getPaymentStatus()));
        order.setShippingAddress(orderRequestDto.getShippingAddress());
        order.setOrderNotes(orderRequestDto.getOrderNotes());
        order.setCreatedAt(LocalDateTime.now());

        orderRepository.save(order);

        // Tạo OrderItem
        List<OrderItem> orderItems = cart.getItems().stream().map(cartItem -> {
            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            Product product = productRepository.findById(cartItem.getProductId().intValue())
                    .orElseThrow(() -> new ProductNotFoundException(cartItem.getProductId().intValue()));
            orderItem.setProduct(product);
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setUnitPrice(cartItem.getPrice());
            return orderItem;
        }).collect(Collectors.toList());

        orderItemRepository.saveAll(orderItems);

        // Xóa giỏ hàng
        cartService.clearCart(cartId);

        // Tạo OrderDto
        OrderDto orderDto = orderMapper.toDto(order, orderItems);
        return orderDto;
    }

    @Override
    public OrderDto getOrderById(Integer id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
        List<OrderItem> orderItems = orderItemRepository.findByOrderOrderId(id);
        return orderMapper.toDto(order, orderItems);
    }

    @Override
    public Page<OrderDto> getAllOrders(Pageable pageable) {
        Page<Order> orders = orderRepository.findAll(pageable);
        return orders.map(order -> {
            List<OrderItem> orderItems = orderItemRepository.findByOrderOrderId(order.getOrderId());
            return orderMapper.toDto(order, orderItems);
        });
    }
    
    @Override
    public List<OrderDto> getOrdersByUserId(Long userId) {
        List<Order> orders = orderRepository.findByUserId(userId);
        return orders.stream()
                .map(order -> orderMapper.toDto(order, orderItemRepository.findByOrderOrderId(order.getOrderId())))
                .toList();
    }

    @Override
    public OrderDto updateOrder(Integer id, OrderDto orderDto) {
        Order existingOrder = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
        validateOrderData(orderDto);
        User user = null;
        if (orderDto.getUserId() != null) {
            user = IuserRepository.findById(orderDto.getUserId())
                    .orElseThrow(() -> new InvalidOrderDataException("Không tìm thấy người dùng với id: " + orderDto.getUserId()));
        }

        Order updatedOrder = orderMapper.toEntity(orderDto);
        updatedOrder.setOrderId(id);
        updatedOrder.setUser(user);
        updatedOrder.setCreatedAt(existingOrder.getCreatedAt());
        Order savedOrder = orderRepository.save(updatedOrder);

        // Xóa OrderItem cũ và thêm mới
        orderItemRepository.deleteAll(orderItemRepository.findByOrderOrderId(id));
        for (OrderItemDto itemDto : orderDto.getOrderItems()) {
            Product product = productRepository.findById(itemDto.getProductId())
                    .orElseThrow(() -> new ProductNotFoundException(itemDto.getProductId()));
            OrderItem orderItem = orderMapper.toOrderItemEntity(itemDto);
            orderItem.setOrder(savedOrder);
            orderItem.setProduct(product);
            orderItemRepository.save(orderItem);
        }

        List<OrderItem> orderItems = orderItemRepository.findByOrderOrderId(savedOrder.getOrderId());
        return orderMapper.toDto(savedOrder, orderItems);
    }

    @Override
    public void cancelOrder(Integer id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
        if (order.getStatus() == Order.Status.Cancelled) {
            throw new InvalidOrderDataException("Đơn hàng đã bị hủy trước đó");
        }
        order.setStatus(Order.Status.Cancelled);
        orderRepository.save(order);
    }

    @Override
    @Transactional
    public OrderDto updateOrderStatus(Integer id, Order.Status status) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
        order.setStatus(status);
        if (status == Order.Status.Delivered) {
            order.setDeliveredAt(LocalDateTime.now());
        }
        Order updatedOrder = orderRepository.save(order);
        List<OrderItem> orderItems = orderItemRepository.findByOrderOrderId(id);
        return orderMapper.toDto(updatedOrder, orderItems);
    }

    private void validateOrderData(OrderDto orderDto) {
        if (orderDto.getTotalAmount() == null || orderDto.getTotalAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidOrderDataException("Tổng tiền phải lớn hơn 0");
        }
        if (orderDto.getShippingAddress() == null || orderDto.getShippingAddress().trim().isEmpty()) {
            throw new InvalidOrderDataException("Địa chỉ giao hàng không được để trống");
        }
        if (orderDto.getOrderItems() == null || orderDto.getOrderItems().isEmpty()) {
            throw new InvalidOrderDataException("Danh sách sản phẩm không được để trống");
        }
        for (OrderItemDto item : orderDto.getOrderItems()) {
            if (item.getProductId() == null) {
                throw new InvalidOrderDataException("ID sản phẩm không được để trống");
            }
            if (item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new InvalidOrderDataException("Số lượng sản phẩm phải lớn hơn 0");
            }
            if (item.getUnitPrice() == null || item.getUnitPrice().compareTo(BigDecimal.ZERO) <= 0) {
                throw new InvalidOrderDataException("Đơn giá sản phẩm phải lớn hơn 0");
            }
        }
    }
}