package com.smartpark;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartpark.module.gate.entity.ParkingRecord;
import com.smartpark.module.gate.mapper.ParkingRecordMapper;
import com.smartpark.module.member.entity.Coupon;
import com.smartpark.module.member.mapper.CouponMapper;
import com.smartpark.module.reservation.entity.Reservation;
import com.smartpark.module.reservation.mapper.ReservationMapper;
import com.smartpark.module.reservation.service.ReservationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SmartParkEndToEndIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private ParkingRecordMapper recordMapper;
    @Autowired
    private ReservationMapper reservationMapper;
    @Autowired
    private ReservationService reservationService;
    @Autowired
    private CouponMapper couponMapper;

    @Test
    void fullLifecyclePhases1Through4() throws Exception {
        // 1. 双端登录与角色越权校验
        String adminToken = loginAndGetToken("admin", "admin123");
        String userToken = loginAndGetToken("demo", "123456");

        // 普通用户访问管理端接口应被拦截 (code=403)
        mockMvc.perform(get("/api/admin/lots").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(403));

        // 2. 管理端创建停车场、2个车位、计费规则（首小时10元，超时5元，免费15分钟，日封顶80元）
        String lotResp = mockMvc.perform(post("/api/admin/lots")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"测试国贸停车场","address":"北京市朝阳区建国门外大街1号","longitude":116.458564,"latitude":39.909652}
                                """))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        long lotId = objectMapper.readTree(lotResp).path("data").path("id").asLong();

        long space1Id = createSpace(adminToken, lotId, "B1", "A", "A01");
        long space2Id = createSpace(adminToken, lotId, "B1", "A", "A02");

        mockMvc.perform(post("/api/admin/charge-rules")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"lotId":%d,"ruleName":"标准规则","vehicleType":"SMALL","freeMinutes":15,"firstHourFee":10.00,"extraHourFee":5.00,"dailyCap":80.00,"enabled":1}
                                """, lotId)))
                .andExpect(jsonPath("$.code").value(200));

        // 小程序端查附近停车场：单价应与生效 ChargeRule 严格一致 (10.00)
        mockMvc.perform(get("/api/mp/lots/nearby").param("lng", "116.458564").param("lat", "39.909652"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].hourlyPrice").value(10.0));

        // 车主绑定车辆
        mockMvc.perform(post("/api/mp/vehicles")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"plateNumber":"京A88729","vehicleType":"SMALL","brandModel":"奥迪A4L"}
                                """))
                .andExpect(jsonPath("$.code").value(200));

        // 3. 阶段4：乐观锁预约车位 + 重复抢占报错 + 超时自动释放校验
        String resResp = mockMvc.perform(post("/api/mp/reservations")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"lotId":%d,"spaceId":%d,"plateNumber":"京A88729"}
                                """, lotId, space1Id)))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        long reservationId = objectMapper.readTree(resResp).path("data").path("id").asLong();

        // 另一辆车尝试抢占已被预约的 space1Id 应失败
        mockMvc.perform(post("/api/mp/reservations")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"lotId":%d,"spaceId":%d,"plateNumber":"京B66666"}
                                """, lotId, space1Id)))
                .andExpect(jsonPath("$.code").value(400));

        // 4. 阶段3：OCR 进场识别（自动命中预约并占用车位）
        MockMultipartFile entryImg = new MockMultipartFile("file", "capture_京A88729.jpg", "image/jpeg", "demo-img".getBytes());
        String entryResp = mockMvc.perform(multipart("/api/admin/gate/recognize-and-process")
                        .file(entryImg)
                        .param("lotId", String.valueOf(lotId))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.action").value("ENTRY"))
                .andExpect(jsonPath("$.data.matchedReservation").value(true))
                .andReturn().getResponse().getContentAsString();
        long recordId = objectMapper.readTree(entryResp).path("data").path("record").path("id").asLong();

        // 将入场时间回拨 2 小时 10 分钟（按3小时计费：首小时10 + 超时2*5 = 20.00元）
        ParkingRecord rec = recordMapper.selectById(recordId);
        rec.setEntryTime(LocalDateTime.now().minusMinutes(130));
        recordMapper.updateById(rec);

        // OCR 离场识别 -> 自动算费 20.00 并生成 UNPAID 订单
        MockMultipartFile exitImg = new MockMultipartFile("file", "exit_京A88729.jpg", "image/jpeg", "demo-img".getBytes());
        String exitResp = mockMvc.perform(multipart("/api/admin/gate/recognize-and-process")
                        .file(exitImg)
                        .param("lotId", String.valueOf(lotId))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.action").value("EXIT"))
                .andExpect(jsonPath("$.data.order.originalAmount").value(20.0))
                .andExpect(jsonPath("$.data.order.status").value("UNPAID"))
                .andReturn().getResponse().getContentAsString();
        long orderId = objectMapper.readTree(exitResp).path("data").path("order").path("id").asLong();

        // 5. 阶段4：投放 7.5 折优惠券 -> 车主领券 -> 使用余额+优惠券支付订单 (20 * 0.75 = 15.00)
        Coupon coupon = new Coupon();
        coupon.setName("节假日7.5折");
        coupon.setCouponType("DISCOUNT");
        coupon.setDiscountValue(new BigDecimal("0.75"));
        coupon.setMinAmount(new BigDecimal("20.00"));
        coupon.setTotalCount(10);
        coupon.setRemainCount(10);
        coupon.setValidStart(LocalDate.now().minusDays(1));
        coupon.setValidEnd(LocalDate.now().plusDays(30));
        coupon.setStatus(1);
        couponMapper.insert(coupon);

        String claimResp = mockMvc.perform(post("/api/mp/coupons/" + coupon.getId() + "/claim")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        long userCouponId = objectMapper.readTree(claimResp).path("data").path("id").asLong();

        mockMvc.perform(post("/api/mp/orders/" + orderId + "/pay")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"channel":"BALANCE","userCouponId":%d}
                                """, userCouponId)))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.order.status").value("PAID"))
                .andExpect(jsonPath("$.data.order.payAmount").value(15.0));

        // 6. 阶段4：测试预约超时自动释放 + 模拟微信充值 + 办理月卡并验证月卡离场免单
        String res2Resp = mockMvc.perform(post("/api/mp/reservations")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"lotId":%d,"spaceId":%d,"plateNumber":"京C99999"}
                                """, lotId, space2Id)))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        long res2Id = objectMapper.readTree(res2Resp).path("data").path("id").asLong();

        Reservation r2 = reservationMapper.selectById(res2Id);
        r2.setExpireTime(LocalDateTime.now().minusMinutes(1));
        reservationMapper.updateById(r2);
        int[] scanCounts = reservationService.scanWarningsAndReleaseExpired();
        assertEquals(1, scanCounts[1]);
        assertEquals("EXPIRED", reservationMapper.selectById(res2Id).getStatus());

        // 模拟微信充值 ¥100 并办理月卡
        mockMvc.perform(post("/api/mp/wallet/recharge")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":100.00,"channel":"WECHAT_SIMULATED"}
                                """))
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(post("/api/mp/monthly-cards/buy")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"lotId":%d,"plateNumber":"京A88729","cardType":"MONTH","payChannel":"WECHAT_SIMULATED"}
                                """, lotId)))
                .andExpect(jsonPath("$.code").value(200));

        // 持有效月卡再次进出 -> 应自动免单并直接置为 PAID
        String mcEntry = mockMvc.perform(multipart("/api/admin/gate/recognize-and-process")
                        .file(entryImg)
                        .param("lotId", String.valueOf(lotId))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.data.action").value("ENTRY"))
                .andReturn().getResponse().getContentAsString();
        long mcRecId = objectMapper.readTree(mcEntry).path("data").path("record").path("id").asLong();
        ParkingRecord mcRec = recordMapper.selectById(mcRecId);
        mcRec.setEntryTime(LocalDateTime.now().minusHours(3));
        recordMapper.updateById(mcRec);

        mockMvc.perform(multipart("/api/admin/gate/recognize-and-process")
                        .file(exitImg)
                        .param("lotId", String.valueOf(lotId))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.monthlyFree").value(true))
                .andExpect(jsonPath("$.data.order.status").value("PAID"))
                .andExpect(jsonPath("$.data.order.payAmount").value(0.0));

        // 7. 阶段5：4 套 ECharts 聚合分析接口校验
        mockMvc.perform(get("/api/admin/analytics/overview").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.kpis.totalLots").value(1))
                .andExpect(jsonPath("$.data.trend7d.dates.length()").value(7));

        mockMvc.perform(get("/api/admin/analytics/orders").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.kpis.paidOrders").value(2))
                .andExpect(jsonPath("$.data.kpis.totalRevenue").value(15.0));

        mockMvc.perform(get("/api/admin/analytics/records").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.totalRecords").value(2));

        mockMvc.perform(get("/api/admin/analytics/reservations").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.kpis.total").value(2));

        // 8. 阶段5：管理员广播通知 + 车主标记已读 + 意见反馈与管理员回复闭环
        mockMvc.perform(post("/api/admin/notifications/send")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"系统升级通知","content":"夜间维护顺利完成"}
                                """))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.sentCount").value(1));

        mockMvc.perform(put("/api/mp/notifications/read-all").header("Authorization", "Bearer " + userToken))
                .andExpect(jsonPath("$.code").value(200));

        String fbResp = mockMvc.perform(post("/api/mp/feedbacks")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"B1层充电车位指示牌建议更亮一些"}
                                """))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        long fbId = objectMapper.readTree(fbResp).path("data").path("id").asLong();

        mockMvc.perform(put("/api/admin/feedbacks/" + fbId + "/reply")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reply":"感谢建议，已安排工程部本周增设LED指引灯"}
                                """))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value("REPLIED"));

        // 9. 阶段6A：订单一键退款 + 退款审计流水校验
        mockMvc.perform(post("/api/admin/orders/" + orderId + "/refund")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason":"演示退款退回钱包"}
                                """))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.refundAmount").value(15.0));

        mockMvc.perform(get("/api/admin/orders/refund-audits").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.length()").value(1));

        // 10. 阶段6B：低置信度 OCR 转人工复核 -> 纠偏放行 -> 反向寻车
        MockMultipartFile lowConfImg = new MockMultipartFile("file", "lowconf_京D77777.jpg", "image/jpeg", "img".getBytes());
        String lowResp = mockMvc.perform(multipart("/api/admin/gate/recognize-and-process")
                        .file(lowConfImg)
                        .param("lotId", String.valueOf(lotId))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.needManualAudit").value(true))
                .andReturn().getResponse().getContentAsString();
        long auditId = objectMapper.readTree(lowResp).path("data").path("audit").path("id").asLong();

        mockMvc.perform(post("/api/admin/gate/audits/" + auditId + "/approve")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correctedPlate":"京A88729"}
                                """))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.action").value("ENTRY"));

        // 阶段6C：反向寻车校验（当前在停车辆应返回车位坐标）
        mockMvc.perform(get("/api/mp/parking/find-car").header("Authorization", "Bearer " + userToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.plateNumber").value("京A88729"))
                .andExpect(jsonPath("$.data.posX").exists());

        // 阶段6B：IoT 设备注册 + 故障上报 + 工单恢复
        mockMvc.perform(post("/api/admin/iot/devices")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"lotId":%d,"spaceId":%d,"deviceCode":"GEO-001","deviceName":"A02地磁","deviceType":"GEOMAGNETIC"}
                                """, lotId, space2Id)))
                .andExpect(jsonPath("$.code").value(200));

        String faultResp = mockMvc.perform(post("/api/admin/iot/sensor-event")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"deviceCode":"GEO-001","eventType":"FAULT","detail":"地磁电量低"}
                                """))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        long warnId = objectMapper.readTree(faultResp).path("data").path("warning").path("id").asLong();

        mockMvc.perform(put("/api/admin/iot/warnings/" + warnId + "/resolve")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"remark":"已更换电池恢复"}
                                """))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value("RESOLVED"));

        // 阶段6C：业主发布共享车位 + 管理员审核通过
        String shareResp = mockMvc.perform(post("/api/mp/sharing/publish")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"lotId":%d,"spaceId":%d,"hourlyPrice":4.00}
                                """, lotId, space2Id)))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        long shareId = objectMapper.readTree(shareResp).path("data").path("id").asLong();

        mockMvc.perform(put("/api/admin/sharing/" + shareId + "/audit")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"approved":true}
                                """))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.auditStatus").value("APPROVED"));
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"username\":\"%s\",\"password\":\"%s\"}", username, password)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(body);
        String token = root.path("data").path("token").asText();
        assertFalse(token.isBlank());
        return token;
    }

    private long createSpace(String adminToken, long lotId, String floor, String area, String spaceNo) throws Exception {
        String resp = mockMvc.perform(post("/api/admin/spaces")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"lotId":%d,"floor":"%s","area":"%s","spaceNo":"%s","spaceType":"NORMAL","status":"FREE"}
                                """, lotId, floor, area, spaceNo)))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resp).path("data").path("id").asLong();
    }
}
