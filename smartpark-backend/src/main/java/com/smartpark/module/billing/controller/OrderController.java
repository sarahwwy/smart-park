package com.smartpark.module.billing.controller;

import com.smartpark.common.api.Result;
import com.smartpark.module.billing.entity.ParkingOrder;
import com.smartpark.module.billing.entity.Payment;
import com.smartpark.module.billing.service.OrderPaymentService;
import com.smartpark.security.UserContext;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class OrderController {

    private final OrderPaymentService orderPaymentService;

    @GetMapping("/api/mp/orders")
    public Result<List<ParkingOrder>> myOrders(@RequestParam(required = false) String status) {
        return Result.ok(orderPaymentService.listUserOrders(UserContext.getUserId(), status));
    }

    @PostMapping("/api/mp/orders/{id}/pay")
    public Result<Map<String, Object>> payOrder(@PathVariable Long id, @RequestBody PayOrderReq req) {
        return Result.ok(orderPaymentService.payOrder(UserContext.getUserId(), id, req.getChannel(), req.getUserCouponId()));
    }

    @GetMapping("/api/admin/orders")
    public Result<List<ParkingOrder>> adminOrders(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String plateNumber) {
        return Result.ok(orderPaymentService.listAllOrders(status, plateNumber));
    }

    @GetMapping("/api/admin/payments")
    public Result<List<Payment>> adminPayments(@RequestParam(required = false) String orderNo) {
        return Result.ok(orderPaymentService.listAllPayments(orderNo));
    }

    @Data
    public static class PayOrderReq {
        private String channel;
        private Long userCouponId;
    }
}
