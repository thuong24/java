package com.example.fresh.controller;

import com.example.fresh.controller.advice.PaymentVerificationTask;
import com.example.fresh.controller.response.ResponseObject;
import com.example.fresh.dto.OrderDto;
import com.example.fresh.dto.OrderRequestDto;
import com.example.fresh.dto.request.OrderRequest;
import com.example.fresh.entity.Order;
import com.example.fresh.service.OrderService;
import com.example.fresh.service.PaymentVerificationService;

import jakarta.validation.Valid;
import jakarta.transaction.Transactional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.SimpleDateFormat;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.Lock;
import java.util.UUID;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    @Value("https://img.vietqr.io")
    private String vietQRBaseUrl;

    @Value("MB")
    private String bankCode;

    @Value("0702775390")
    private String accountNumber;

    @Value("PHANNGOCTHUONG")
    private String accountName;

    @Value("https://script.googleusercontent.com/macros/echo?user_content_key=AehSKLg2w56VaVY1haKx2QFSFXMdamDD8AkcnVh9eviecnBIAgPlAC2S2GqxYdOYPrGkV7R3sPL9JGShHZ-VMQeGb4b1xFU7xhVX2pYbEd4QfRxvM7h_6hfKcCdNA8fEtsvcrcyBGMICLxOiQ78yxqKTHrGZna-2_1YvwIn-amzi1kulTwTyduNw-Xjt5v-eKSI70KrO3BbNNMAyHw1sE1A8rCRjnnUIjpz7-NRtYze_0OdS48-WtaBujF4MS7T9N7n2cel-PFOSjEVCAeJhOrFCM21LXvkzyA&lib=M_4gvyoaq79SGqdxdq4W8ONe8DhPhAC8H")
    private String sheetUrl;

    private final OrderService orderService;
    private final PaymentVerificationService verificationService;
    public OrderController(OrderService orderService, PaymentVerificationService verificationService) {
        this.orderService = orderService;
        this.verificationService = verificationService;
    }

    public class OrderInfo {
        private Map<String, Object> data;
        private long createdAt;

        public OrderInfo(Map<String, Object> data) {
            this.data = data;
            this.createdAt = Instant.now().toEpochMilli();
        }

        public Map<String, Object> getData() {
            return data;
        }

        public long getCreatedAt() {
            return createdAt;
        }
    }
    
    private final ConcurrentHashMap<String, OrderInfo> orderCodeMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Lock> orderLocks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, PaymentVerificationTask> taskMap = new ConcurrentHashMap<>();
    private static final long TTL_SECONDS = 30 * 60 * 1000; // 30 phút TTL
    private static final long VERIFICATION_TIMEOUT = 3 * 60 * 1000; // 3 phút timeout
    private static final Logger logger = LoggerFactory.getLogger(OrderController.class);

    private Lock getLock(String key) {
        return orderLocks.computeIfAbsent(key, k -> new ReentrantLock());
    }

    private void cleanupExpiredEntries() {
        long currentTime = Instant.now().toEpochMilli();
        orderCodeMap.entrySet().removeIf(entry -> (currentTime - entry.getValue().createdAt) > TTL_SECONDS);
        orderLocks.entrySet().removeIf(entry -> !orderCodeMap.containsKey(entry.getKey()));
        taskMap.entrySet().removeIf(entry -> (currentTime - entry.getValue().getLastCheckedAt()) > VERIFICATION_TIMEOUT);
    }

    @PostMapping("/qr")
    public ResponseEntity<?> createOrderWithQR(@RequestBody @Valid OrderRequest orderRequest) {
        logger.info("Received orderRequest: {}", orderRequest);
        try {
            double totalPrice = orderRequest.getTotalPrice();
            String orderCode;

            int maxRetries = 3;
            int attempt = 0;
            do {
                // orderCode = "DH2508252317";
                orderCode = "DH" + new SimpleDateFormat("yyMMddHHmm").format(new Date());
                if (attempt > maxRetries) {
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body("Không thể tạo mã đơn hàng duy nhất sau nhiều lần thử");
                }
            } while (orderCodeMap.containsKey(orderCode));

            Lock lock = getLock(orderCode);
            lock.lock();
            try {
                cleanupExpiredEntries();

                String description = orderCode;
                if (description.length() > 50) {
                    description = description.substring(0, 50);
                }

                String qrCodeUrl = String.format(
                        "%s/image/%s-%s-qr_only.png?amount=%.2f&addInfo=%s&accountName=%s",
                        vietQRBaseUrl, bankCode, accountNumber, totalPrice, description, accountName);

                Map<String, Object> orderInfo = new ConcurrentHashMap<>();
                orderInfo.put("totalPrice", totalPrice);

                orderCodeMap.put(orderCode, new OrderInfo(orderInfo));

                return ResponseEntity.ok(Map.of(
                        "qrCodeUrl", qrCodeUrl,
                        "orderCode", orderCode));
            } finally {
                lock.unlock();
            }
        } catch (Exception e) {
            logger.error("Error creating QR code: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Lỗi khi tạo mã QR");
        }
    }

    @PostMapping("/verify-payment-async")
    public ResponseEntity<?> startPaymentVerification(@RequestBody Map<String, String> request) {
        String orderCode = request.get("orderCode");
        if (orderCode == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("status", "ERROR", "message", "Mã đơn hàng không được cung cấp!"));
        }

        String taskId = UUID.randomUUID().toString();
        Lock lock = getLock(orderCode);
        lock.lock();
        try {
            cleanupExpiredEntries();
            OrderInfo orderInfo = orderCodeMap.get(orderCode);
            if (orderInfo == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("status", "ERROR", "message", "Đơn hàng không còn tồn tại hoặc đã được xử lý!"));
            }

            PaymentVerificationTask task = new PaymentVerificationTask(taskId, orderCode);
            taskMap.put(taskId, task);

            verificationService.startVerificationTask(task, orderCodeMap, taskMap, sheetUrl);

            return ResponseEntity.ok(Map.of(
                    "status", "PENDING",
                    "message", "Đang kiểm tra thanh toán. Vui lòng kiểm tra trạng thái sau.",
                    "taskId", taskId
            ));
        } finally {
            lock.unlock();
        }
    }

    @Async("taskExecutor")
    @Transactional
    public void startVerificationTask(PaymentVerificationTask task) {
        logger.info("Starting verification task for taskId: {}", task.getTaskId());
        Lock lock = getLock(task.getOrderCode());
        lock.lock();
        try {
            OrderInfo orderInfo = orderCodeMap.get(task.getOrderCode());
            if (orderInfo == null) {
                task.setStatus("ERROR");
                task.setMessage("Đơn hàng không tồn tại!");
                return;
            }

            Double expectedAmount = (Double) orderInfo.data.get("totalPrice");
            int maxAttempts = 36;
            int attempt = 0;
            boolean isPaid = false;
            Double transferAmount = null;

            while (attempt < maxAttempts) {
                RestTemplate restTemplate = new RestTemplate();
                ResponseEntity<Map> response = restTemplate.getForEntity(sheetUrl, Map.class);

                if (response.getStatusCode() != HttpStatus.OK || response.getBody() == null) {
                    task.setStatus("ERROR");
                    task.setMessage("Không thể lấy dữ liệu!");
                    break;
                }

                List<Map<String, Object>> transactions = (List<Map<String, Object>>) response.getBody().get("data");

                Optional<Map<String, Object>> matchedTransaction = transactions.stream()
                    .filter(tx -> {
                        String codeTT = (String) tx.get("Code TT");
                        Object amountObj = tx.get("Số tiền");
                        if (codeTT == null || amountObj == null) return false;

                        try {
                            double amount = Double.parseDouble(amountObj.toString());
                            return codeTT.equalsIgnoreCase(task.getOrderCode()) &&
                                Math.abs(amount - expectedAmount) < 0.01;
                        } catch (NumberFormatException e) {
                            return false;
                        }
                    })
                    .findFirst();

                if (matchedTransaction.isPresent()) {
                    isPaid = true;
                    break;
                }

                Thread.sleep(5000);
                task.setLastCheckedAt(System.currentTimeMillis());
                attempt++;
            }


            if (isPaid) {

                task.setStatus("SUCCESS");
                task.setMessage("Thanh toán thành công");
            } else {
                task.setStatus("ERROR");
                task.setMessage("Thanh toán thất bại!");
                orderCodeMap.remove(task.getOrderCode());
            }
        } catch (Exception e) {
            logger.error("Error in verification task for taskId {}: {}", task.getTaskId(), e.getMessage());
            task.setStatus("ERROR");
            task.setMessage("Lỗi khi kiểm tra thanh toán: " + e.getMessage());
        } finally {
            lock.unlock();
        }
    }

    @GetMapping("/check-payment-status/{taskId}")
    public ResponseEntity<?> checkPaymentStatus(@PathVariable String taskId) {
        logger.info("Checking payment status for taskId: {}", taskId);
        cleanupExpiredEntries();
        PaymentVerificationTask task = taskMap.get(taskId);
        if (task == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "status", "ERROR",
                            "message", "Task không tồn tại"
                    ));
        }

        long currentTime = System.currentTimeMillis();
        if (currentTime - task.getLastCheckedAt() > VERIFICATION_TIMEOUT) {
            task.setStatus("ERROR");
            task.setMessage("Thanh toán thất bại!");
            taskMap.remove(taskId);
            String orderCode = task.getOrderCode();
            if (orderCode != null) {
                orderCodeMap.remove(orderCode);
                orderLocks.remove(orderCode);
            } else {
                logger.warn("OrderCode is null for taskId: {}", taskId);
            }
        }

        Map<String, Object> response = new ConcurrentHashMap<>();
        response.put("status", task.getStatus());
        response.put("message", task.getMessage() != null ? task.getMessage() : "");

        return ResponseEntity.ok(response);
    }

    @PostMapping
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ResponseObject<OrderDto>> createOrder(
            @RequestParam Long cartId,
            @Valid @RequestBody OrderRequestDto orderRequestDto) {
        OrderDto orderDto = orderService.createOrder(cartId, orderRequestDto);
        return ResponseEntity.ok(new ResponseObject<>(HttpStatus.OK, "Order created successfully", orderDto));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<OrderDto> getOrderById(@PathVariable Integer id) {
        OrderDto orderDto = orderService.getOrderById(id);
        return ResponseEntity.ok(orderDto);
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<List<OrderDto>> getOrdersByUserId(@PathVariable Long userId) {
        List<OrderDto> orders = orderService.getOrdersByUserId(userId);
        return ResponseEntity.ok(orders);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<OrderDto> updateOrder(@PathVariable Integer id, @Valid @RequestBody OrderDto orderDto) {
        OrderDto updatedOrder = orderService.updateOrder(id, orderDto);
        return ResponseEntity.ok(updatedOrder);
    }

    @DeleteMapping("/{id}/cancel")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Void> cancelOrder(@PathVariable Integer id) {
        orderService.cancelOrder(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseObject<Page<OrderDto>> getAllOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt,desc") String[] sort) {
        Sort.Order order = new Sort.Order(Sort.Direction.fromString(sort[1]), sort[0]);
        Pageable pageable = PageRequest.of(page, size, Sort.by(order));
        return new ResponseObject<>(HttpStatus.OK, "Success", orderService.getAllOrders(pageable));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<OrderDto> updateOrderStatus(@PathVariable Integer id, @Valid @RequestBody StatusUpdateRequest statusUpdateRequest) {
        OrderDto updatedOrder = orderService.updateOrderStatus(id, statusUpdateRequest.getStatus());
        return ResponseEntity.ok(updatedOrder);
    }

    public static class StatusUpdateRequest {
        private Order.Status status;

        public Order.Status getStatus() {
            return status;
        }

        public void setStatus(Order.Status status) {
            this.status = status;
        }
    }
}