package com.example.fresh.service.impl;

import com.example.fresh.dto.CouponApplicationResult;
import com.example.fresh.dto.CouponDto;
import com.example.fresh.entity.Coupon;
import com.example.fresh.exception.CouponNotFoundException;
import com.example.fresh.exception.InvalidCouponDataException;
import com.example.fresh.mapper.CouponMapper;
import com.example.fresh.repository.CouponRepository;
import com.example.fresh.service.CouponService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CouponServiceImpl implements CouponService {

    private final CouponRepository couponRepository;
    private final CouponMapper couponMapper;

    public CouponServiceImpl(CouponRepository couponRepository, CouponMapper couponMapper) {
        this.couponRepository = couponRepository;
        this.couponMapper = couponMapper;
    }

    @Scheduled(cron = "0 0 12 * * ?") // 12h trưa mỗi ngày
    public void generateDailyCoupons() {
        // Xóa tất cả mã giảm giá cũ
        couponRepository.deleteAll();

        // Tạo 5 mã giảm giá mới
        double[] discountPercentages = {10.0, 20.0, 25.0, 30.0, 40.0};
        double[] minOrderValues = {350000, 750000, 1200000, 2350000, 5500000}; // VNĐ
        double[] maxDiscountValues = {50000, 100000, 200000, 500000, 1000000}; // VNĐ

        for (int i = 0; i < discountPercentages.length; i++) {
            CouponDto couponDto = new CouponDto();
            couponDto.setCode(generateCouponCode());
            couponDto.setDiscountPercentage(discountPercentages[i]);
            couponDto.setMinOrderValue(minOrderValues[i]);
            couponDto.setMaxDiscountValue(maxDiscountValues[i]);
            couponDto.setExpiresAt(LocalDateTime.now().plusDays(7));
            couponDto.setMaxUsage(calculateMaxUsage(discountPercentages[i]));
            couponDto.setUsedCount(0);

            createCoupon(couponDto);
        }
    }

    @Override
    public CouponDto createCoupon(CouponDto couponDto) {
        validateCouponData(couponDto);
        Coupon coupon = couponMapper.toEntity(couponDto);
        Coupon savedCoupon = couponRepository.save(coupon);
        return couponMapper.toDto(savedCoupon);
    }

    @Override
    public CouponDto getCouponById(Long id) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new CouponNotFoundException("Không tìm thấy mã giảm giá với id: " + id));
        return couponMapper.toDto(coupon);
    }

    @Override
    public List<CouponDto> getAllCoupons() {
        return couponRepository.findAll()
                .stream()
                .map(couponMapper::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public Page<CouponDto> getAllCoupons(Pageable pageable) {
        return couponRepository.findAll(pageable)
                .map(couponMapper::toDto);
    }

    @Override
    public CouponDto updateCoupon(Long id, CouponDto couponDto) {
        Coupon existingCoupon = couponRepository.findById(id)
                .orElseThrow(() -> new CouponNotFoundException("Không tìm thấy mã giảm giá với id: " + id));
        validateCouponData(couponDto);
        Coupon updatedCoupon = couponMapper.toEntity(couponDto);
        updatedCoupon.setId(id);
        Coupon savedCoupon = couponRepository.save(updatedCoupon);
        return couponMapper.toDto(savedCoupon);
    }

    @Override
    public void deleteCoupon(Long id) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> new CouponNotFoundException("Không tìm thấy mã giảm giá với id: " + id));
        couponRepository.delete(coupon);
    }

    @Override
    public CouponApplicationResult applyCoupon(String code, double orderTotal) {
        Coupon coupon = couponRepository.findByCode(code)
                .orElseThrow(() -> new CouponNotFoundException("Không tìm thấy mã giảm giá: " + code));

        // Validate coupon
        if (coupon.getExpiresAt().isBefore(LocalDateTime.now())) {
            return new CouponApplicationResult(code, 0.0, orderTotal, "Mã giảm giá đã hết hạn.", false);
        }
        if (coupon.getUsedCount() >= coupon.getMaxUsage()) {
            return new CouponApplicationResult(code, 0.0, orderTotal, "Mã giảm giá đã đạt số lượt sử dụng tối đa.", false);
        }
        if (orderTotal < coupon.getMinOrderValue()) {
            return new CouponApplicationResult(code, 0.0, orderTotal, 
                "Tổng giá trị đơn hàng không đạt mức tối thiểu " + coupon.getMinOrderValue() + " VNĐ.", false);
        }

        // Calculate discount
        double discountAmount = orderTotal * (coupon.getDiscountPercentage() / 100.0);
        if (discountAmount > coupon.getMaxDiscountValue()) {
            discountAmount = coupon.getMaxDiscountValue();
        }
        double discountedTotal = orderTotal - discountAmount;

        // Update used count
        coupon.setUsedCount(coupon.getUsedCount() + 1);
        couponRepository.save(coupon);

        return new CouponApplicationResult(code, discountAmount, discountedTotal, 
            "Áp dụng mã giảm giá thành công.", true);
    }

    private String generateCouponCode() {
        String code;
        do {
            code = "DISCOUNT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } while (couponRepository.existsByCode(code));
        return code;
    }

    private int calculateMaxUsage(double discountPercentage) {
        if (discountPercentage >= 40.0) return 10;
        if (discountPercentage >= 30.0) return 20;
        if (discountPercentage >= 20.0) return 30;
        return 50;
    }

    private void validateCouponData(CouponDto couponDto) {
        if (couponDto.getCode() == null || couponDto.getCode().trim().isEmpty()) {
            throw new InvalidCouponDataException("Mã giảm giá không được để trống");
        }
        if (couponRepository.existsByCode(couponDto.getCode()) && couponDto.getId() == null) {
            throw new InvalidCouponDataException("Mã giảm giá đã tồn tại");
        }
        if (couponDto.getDiscountPercentage() <= 0 || couponDto.getDiscountPercentage() > 100) {
            throw new InvalidCouponDataException("Tỷ lệ giảm giá phải nằm trong khoảng 0 đến 100%");
        }
        if (couponDto.getMinOrderValue() < 0) {
            throw new InvalidCouponDataException("Giá trị đơn hàng tối thiểu không được âm");
        }
        if (couponDto.getMaxDiscountValue() < 0) {
            throw new InvalidCouponDataException("Giá trị giảm tối đa không được âm");
        }
        if (couponDto.getExpiresAt() == null || couponDto.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new InvalidCouponDataException("Ngày hết hạn phải là tương lai");
        }
        if (couponDto.getMaxUsage() != null && couponDto.getMaxUsage() < 0) {
            throw new InvalidCouponDataException("Số lượt sử dụng tối đa không được âm");
        }
        if (couponDto.getUsedCount() < 0) {
            throw new InvalidCouponDataException("Số lượt đã sử dụng không được âm");
        }
    }
}