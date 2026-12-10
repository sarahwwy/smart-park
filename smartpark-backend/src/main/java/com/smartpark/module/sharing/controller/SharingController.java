package com.smartpark.module.sharing.controller;

import com.smartpark.common.api.Result;
import com.smartpark.module.sharing.entity.SharedSpaceListing;
import com.smartpark.module.sharing.service.SharingService;
import com.smartpark.security.UserContext;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class SharingController {

    private final SharingService sharingService;

    @PostMapping("/api/mp/sharing/publish")
    public Result<SharedSpaceListing> publish(@RequestBody PublishReq req) {
        return Result.ok(sharingService.publish(
                UserContext.getUserId(),
                req.getLotId(),
                req.getSpaceId(),
                req.getShareStart(),
                req.getShareEnd(),
                req.getHourlyPrice()
        ));
    }

    @GetMapping("/api/mp/sharing/mine")
    public Result<List<SharedSpaceListing>> mine() {
        return Result.ok(sharingService.listMine(UserContext.getUserId()));
    }

    @GetMapping("/api/mp/sharing/available")
    public Result<List<SharedSpaceListing>> available(@RequestParam(required = false) Long lotId) {
        return Result.ok(sharingService.listAvailable(lotId));
    }

    @GetMapping("/api/admin/sharing/list")
    public Result<List<SharedSpaceListing>> adminList(@RequestParam(required = false) String auditStatus) {
        return Result.ok(sharingService.adminList(auditStatus));
    }

    @PutMapping("/api/admin/sharing/{id}/audit")
    public Result<SharedSpaceListing> audit(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        boolean approved = body != null && Boolean.TRUE.equals(body.get("approved"));
        return Result.ok(sharingService.audit(id, approved));
    }

    @Data
    public static class PublishReq {
        private Long lotId;
        private Long spaceId;
        private LocalDateTime shareStart;
        private LocalDateTime shareEnd;
        private BigDecimal hourlyPrice;
    }
}
