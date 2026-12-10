package com.smartpark.module.message.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpark.common.exception.BizException;
import com.smartpark.module.auth.entity.AppUser;
import com.smartpark.module.auth.mapper.AppUserMapper;
import com.smartpark.module.message.entity.Feedback;
import com.smartpark.module.message.entity.Notification;
import com.smartpark.module.message.mapper.FeedbackMapper;
import com.smartpark.module.message.mapper.NotificationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final NotificationMapper notificationMapper;
    private final FeedbackMapper feedbackMapper;
    private final AppUserMapper userMapper;

    public List<Notification> listAllNotifications() {
        return notificationMapper.selectList(
                new LambdaQueryWrapper<Notification>().orderByDesc(Notification::getId).last("LIMIT 100")
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public int sendNotification(Long targetUserId, String title, String content, String msgType) {
        if (!StringUtils.hasText(title) || !StringUtils.hasText(content)) {
            throw new BizException("通知标题和内容不能为空");
        }
        String type = StringUtils.hasText(msgType) ? msgType : "SYSTEM";
        if (targetUserId != null) {
            insertNotice(targetUserId, title.trim(), content.trim(), type);
            return 1;
        }
        List<AppUser> users = userMapper.selectList(
                new LambdaQueryWrapper<AppUser>()
                        .eq(AppUser::getRole, "USER")
                        .eq(AppUser::getStatus, 1)
        );
        for (AppUser u : users) {
            insertNotice(u.getId(), title.trim(), content.trim(), type);
        }
        return users.size();
    }

    public void markRead(Long userId, Long notificationId) {
        Notification n = notificationMapper.selectById(notificationId);
        if (n != null && n.getUserId().equals(userId)) {
            n.setIsRead(1);
            notificationMapper.updateById(n);
        }
    }

    public void markAllRead(Long userId) {
        List<Notification> unread = notificationMapper.selectList(
                new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getUserId, userId)
                        .eq(Notification::getIsRead, 0)
        );
        for (Notification n : unread) {
            n.setIsRead(1);
            notificationMapper.updateById(n);
        }
    }

    public Feedback submitFeedback(Long userId, String content, String images) {
        if (!StringUtils.hasText(content)) {
            throw new BizException("反馈内容不能为空");
        }
        Feedback fb = new Feedback();
        fb.setUserId(userId);
        fb.setContent(content.trim());
        fb.setImages(images);
        fb.setStatus("PENDING");
        feedbackMapper.insert(fb);
        return fb;
    }

    public List<Feedback> listUserFeedbacks(Long userId) {
        return feedbackMapper.selectList(
                new LambdaQueryWrapper<Feedback>()
                        .eq(Feedback::getUserId, userId)
                        .orderByDesc(Feedback::getId)
        );
    }

    public List<Feedback> listAllFeedbacks(String status) {
        LambdaQueryWrapper<Feedback> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) {
            qw.eq(Feedback::getStatus, status);
        }
        qw.orderByDesc(Feedback::getId);
        return feedbackMapper.selectList(qw);
    }

    @Transactional(rollbackFor = Exception.class)
    public Feedback replyFeedback(Long feedbackId, String reply) {
        if (!StringUtils.hasText(reply)) {
            throw new BizException("回复内容不能为空");
        }
        Feedback fb = feedbackMapper.selectById(feedbackId);
        if (fb == null) {
            throw new BizException(404, "反馈记录不存在");
        }
        fb.setReply(reply.trim());
        fb.setStatus("REPLIED");
        fb.setReplyTime(LocalDateTime.now());
        feedbackMapper.updateById(fb);

        insertNotice(fb.getUserId(), "意见反馈已回复",
                "您提交的意见反馈已收到管理员回复：" + reply.trim(), "SYSTEM");
        return fb;
    }

    private void insertNotice(Long userId, String title, String content, String msgType) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setTitle(title);
        n.setContent(content);
        n.setMsgType(msgType);
        n.setIsRead(0);
        notificationMapper.insert(n);
    }
}
