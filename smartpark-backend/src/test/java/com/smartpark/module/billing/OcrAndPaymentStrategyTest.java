package com.smartpark.module.billing;

import com.smartpark.module.billing.payment.BalancePaymentStrategy;
import com.smartpark.module.billing.payment.PaymentChannel;
import com.smartpark.module.billing.payment.PaymentStrategy;
import com.smartpark.module.billing.payment.PaymentStrategyFactory;
import com.smartpark.module.billing.payment.SimulatedWechatPaymentStrategy;
import com.smartpark.module.gate.ocr.MockPlateOcrService;
import com.smartpark.module.gate.ocr.PlateOcrResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OcrAndPaymentStrategyTest {

    @Test
    void mockOcrExtractsPlateFromFilename() {
        MockPlateOcrService ocr = new MockPlateOcrService();
        PlateOcrResult result = ocr.recognize(new byte[]{1, 2, 3}, "capture_京AD95527.png");
        assertEquals("京AD95527", result.getPlateNumber());
        assertEquals("GREEN", result.getPlateColor());
        assertEquals("mock", result.getProvider());
    }

    @Test
    void paymentFactoryDispatchesBalanceAndSimulatedWechat() {
        PaymentStrategyFactory factory = new PaymentStrategyFactory(
                List.of(new BalancePaymentStrategy(), new SimulatedWechatPaymentStrategy())
        );

        PaymentStrategy.PaymentReceipt balanceReceipt = factory.get(PaymentChannel.BALANCE).pay(
                PaymentStrategy.PaymentRequest.builder()
                        .userId(2L)
                        .orderNo("P0202612100001")
                        .amount(new BigDecimal("15.00"))
                        .build()
        );
        assertEquals(PaymentChannel.BALANCE, balanceReceipt.getChannel());
        assertTrue(balanceReceipt.getTransactionNo().startsWith("BAL"));

        PaymentStrategy.PaymentReceipt wxReceipt = factory.get(PaymentChannel.WECHAT_SIMULATED).pay(
                PaymentStrategy.PaymentRequest.builder()
                        .userId(2L)
                        .orderNo("P0202612100002")
                        .amount(new BigDecimal("18.50"))
                        .build()
        );
        assertEquals(PaymentChannel.WECHAT_SIMULATED, wxReceipt.getChannel());
        assertTrue(wxReceipt.getTransactionNo().startsWith("WXSIM"));
    }
}
