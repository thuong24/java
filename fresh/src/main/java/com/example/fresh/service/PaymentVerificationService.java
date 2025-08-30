package com.example.fresh.service;

import com.example.fresh.controller.OrderController;
import com.example.fresh.controller.advice.PaymentVerificationTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class PaymentVerificationService {

    private static final Logger logger = LoggerFactory.getLogger(PaymentVerificationService.class);

    @Async("taskExecutor")
    @Transactional
    public void startVerificationTask(PaymentVerificationTask task,
                                      ConcurrentHashMap<String, OrderController.OrderInfo> orderCodeMap,
                                      ConcurrentHashMap<String, PaymentVerificationTask> taskMap,
                                      String sheetUrl) {
        logger.info("Starting verification task for taskId: {}", task.getTaskId());

        Lock lock = new ReentrantLock();
        lock.lock();
        try {
            OrderController.OrderInfo orderInfo = orderCodeMap.get(task.getOrderCode());
            if (orderInfo == null) {
                task.setStatus("ERROR");
                task.setMessage("Đơn hàng không tồn tại!");
                return;
            }

            Double expectedAmount = (Double) orderInfo.getData().get("totalPrice");
            int maxAttempts = 36;
            boolean isPaid = false;

            for (int attempt = 0; attempt < maxAttempts; attempt++) {
                RestTemplate restTemplate = new RestTemplate();
                ResponseEntity<Map> response = restTemplate.getForEntity(sheetUrl, Map.class);

                if (response.getStatusCode() != HttpStatus.OK || response.getBody() == null) {
                    task.setStatus("ERROR");
                    task.setMessage("Không thể lấy dữ liệu!");
                    break;
                }

                List<Map<String, Object>> transactions =
                        (List<Map<String, Object>>) response.getBody().get("data");

                boolean found = transactions.stream()
                        .anyMatch(tx -> {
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
                        });

                if (found) {
                    isPaid = true;
                    break;
                }

                Thread.sleep(5000);
                task.setLastCheckedAt(System.currentTimeMillis());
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
}
