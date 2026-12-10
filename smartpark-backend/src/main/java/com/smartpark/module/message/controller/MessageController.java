package com.smartpark.module.message.controller;

import com.smartpark.common.api.Result;
import com.smartpark.module.message.entity.Feedback;
import com.smartpark.module.message.entity.Notification;
import com.smartpark.module.message.service.MessageService;
import com.smartpark.security.UserContext;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    @GetMapping("/api/admin/notifications")
    public Result<List<Notification>> adminNotifications() {
        return Result.ok(messageService.listAllNotifications());
    }

    @PostMapping("/api/admin/notifications/send")
    public Result<Map<String, Object>> sendNotification(@RequestBody SendNoticeReq req) {
        int sentCount = messageService.sendNotification(req.getUserId(), req.getTitle(), req.getContent(), req.getMsgType());
        return Result.ok(Map.of("sentCount", sentCount));
    }

    @PutMapping("/api/mp/notifications/{id}/read")
    public Result<Void> markRead(@PathVariable Long id) {
        messageService.markRead(UserContext.getUserId(), id);
        return Result.ok();
    }

    @PutMapping("/api/mp/notifications/read-all")
    public Result<Void> markAllRead() {
        messageService.markAllRead(UserContext.getUserId());
        return Result.ok();
    }

    @GetMapping("/api/mp/feedbacks")
    public Result<List<Feedback>> myFeedbacks() {
        return Result.ok(messageService.listUserFeedbacks(UserContext.getUserId()));
    }

    @PostMapping("/api/mp/feedbacks")
    public Result<Feedback> submitFeedback(@RequestBody SubmitFeedbackReq req) {
        return Result.ok(messageService.submitFeedback(UserContext.getUserId(), req.getContent(), req.getImages()));
    }

    @GetMapping("/api/admin/feedbacks")
    public Result<List<Feedback>> adminFeedbacks(@RequestParam(required = false) String status) {
        return Result.ok(messageService.listAllFeedbacks(status));
    }

    @PutMapping("/api/admin/feedbacks/{id}/reply")
    public Result<Feedback> replyFeedback(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return Result.ok(messageService.replyFeedback(id, body.get("reply")));
    }

    @Data
    public static class SendNoticeReq {
        private Long userId;
        private String title;
        private String content;
        private String msgType;
    }

    @Data
    public static class SubmitFeedbackReq {
        private String content;
        private String images;
    }
}
