package com.anxun.safetyloop.notification;

import com.anxun.safetyloop.common.BizException;
import com.anxun.safetyloop.common.PageQuery;
import com.anxun.safetyloop.common.PageResult;
import com.anxun.safetyloop.common.Result;
import com.anxun.safetyloop.common.ResultCode;
import com.anxun.safetyloop.security.UserContext;
import com.anxun.safetyloop.vo.NotifyVO;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;


    /**
     * 我的通知分页。
     *
     * receiverId 永远从登录上下文获取，
     * 不允许前端传递。
     */
    @GetMapping
    public Result<PageResult<NotifyVO>> page(
            @Valid PageQuery query,
            @RequestParam(required = false) Long projectId
    ) {

        Long userId = currentUserId();

        return Result.ok(
                notificationService.page(
                        query,
                        userId,
                        projectId
                )
        );
    }


    /**
     * 当前用户未读数量。
     */
    @GetMapping("/unread-count")
    public Result<Long> unreadCount(
            @RequestParam(required = false) Long projectId
    ) {

        Long userId = currentUserId();

        return Result.ok(
                notificationService.unreadCount(
                        userId,
                        projectId
                )
        );
    }


    /**
     * 标记单条通知已读。
     */
    @PostMapping("/{notificationId}/read")
    public Result<Void> markRead(
            @PathVariable Long notificationId
    ) {

        Long userId = currentUserId();

        notificationService.markRead(
                notificationId,
                userId
        );

        return Result.ok();
    }


    /**
     * 全部标记已读。
     */
    @PostMapping("/read-all")
    public Result<Void> markAllRead(
            @RequestParam(required = false) Long projectId
    ) {

        Long userId = currentUserId();

        notificationService.markAllRead(
                userId,
                projectId
        );

        return Result.ok();
    }


    /**
     * 从登录上下文获取用户 ID。
     */
    private Long currentUserId() {

        Long userId = UserContext.getUserId();

        if (userId == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }

        return userId;
    }
}