package com.example.fresh.mapper;

import com.example.fresh.dto.CouponDto;
import com.example.fresh.entity.Coupon;
import org.springframework.stereotype.Component;

@Component
public class CouponMapper {

    public Coupon toEntity(CouponDto couponDto) {
        Coupon coupon = new Coupon();
        coupon.setId(couponDto.getId());
        coupon.setCode(couponDto.getCode());
        coupon.setDiscountPercentage(couponDto.getDiscountPercentage());
        coupon.setMinOrderValue(couponDto.getMinOrderValue());
        coupon.setMaxDiscountValue(couponDto.getMaxDiscountValue());
        coupon.setExpiresAt(couponDto.getExpiresAt());
        coupon.setMaxUsage(couponDto.getMaxUsage());
        coupon.setUsedCount(couponDto.getUsedCount());
        return coupon;
    }

    public CouponDto toDto(Coupon coupon) {
        CouponDto couponDto = new CouponDto();
        couponDto.setId(coupon.getId());
        couponDto.setCode(coupon.getCode());
        couponDto.setDiscountPercentage(coupon.getDiscountPercentage());
        couponDto.setMinOrderValue(coupon.getMinOrderValue());
        couponDto.setMaxDiscountValue(coupon.getMaxDiscountValue());
        couponDto.setExpiresAt(coupon.getExpiresAt());
        couponDto.setMaxUsage(coupon.getMaxUsage());
        couponDto.setUsedCount(coupon.getUsedCount());
        return couponDto;
    }
}