package com.example.fresh.service;

import com.example.fresh.dto.CouponApplicationResult;
import com.example.fresh.dto.CouponDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CouponService {
    void generateDailyCoupons();
    CouponDto createCoupon(CouponDto couponDto);
    CouponDto getCouponById(Long id);
    List<CouponDto> getAllCoupons();
    Page<CouponDto> getAllCoupons(Pageable pageable);
    CouponDto updateCoupon(Long id, CouponDto couponDto);
    void deleteCoupon(Long id);
    CouponApplicationResult applyCoupon(String code, double orderTotal);
}