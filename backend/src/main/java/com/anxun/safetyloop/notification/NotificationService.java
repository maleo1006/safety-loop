package com.anxun.safetyloop.notification;

import com.anxun.safetyloop.common.PageQuery;
import com.anxun.safetyloop.common.PageResult;
import com.anxun.safetyloop.entity.NotifyRecord;
import com.anxun.safetyloop.entity.ProjectMember;
import com.anxun.safetyloop.messaging.event.HazardEvent;
import com.anxun.safetyloop.messaging.event.HazardEventType;
import com.anxun.safetyloop.vo.NotifyVO;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationMapper notificationMapper;

    private static final String TYPE_DISPATCHED = "HAZARD_DISPATCHED";
    private static final String TYPE_RECTIFIED = "HAZARD_RECTIFIED";
    private static final String TYPE_REJECTED = "HAZARD_REJECTED";
    private static final String TYPE_CLOSED = "HAZARD_CLOSED";
    private static final String TYPE_OVERDUE = "HAZARD_OVERDUE";

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");


    /**
     * 消费业务事件并生成站内通知。
     *
     * 整个事件的通知插入处于一个数据库事务中。
     * 发生异常时全部回滚，让 RabbitMQ 重新投递。
     */
    @Transactional(rollbackFor = Exception.class)
    public void handleEvent(HazardEvent event) {
        log.info("消费事件并生成通知：{}", event);
        validateEvent(event);

        Set<Long> receivers = resolveReceivers(event);

        if (receivers.isEmpty()) {
            log.warn(
                    "当前事件没有有效通知接收人，eventId={}, eventType={}",
                    event.eventId(),
                    event.eventType()
            );
            return;
        }

        NotificationTemplate template = buildTemplate(event);

        for (Long receiverId : receivers) {

            NotifyRecord record = new NotifyRecord();

            record.setId(IdWorker.getId());
            record.setProjectId(event.projectId());
            record.setHazardId(event.hazardId());
            record.setReceiverId(receiverId);

            record.setType(template.type());
            record.setTitle(template.title());
            record.setContent(template.content());

            record.setChannel("INAPP");
            record.setReadFlag(0);

            // eventId + receiverId，保证每个人对同一个事件只收一次
            record.setBizKey(
                    event.eventId() + ":" + receiverId
            );

            record.setSentAt(LocalDateTime.now());

            notificationMapper.insertIfAbsent(record);
        }

        log.info(
                "通知事件处理完成，eventId={}, eventType={}, receivers={}",
                event.eventId(),
                event.eventType(),
                receivers.size()
        );
    }


    /**
     * 根据事件类型确定接收人。
     *
     * 注意：这里运行在 RabbitMQ 消费线程中，
     * 不允许使用 UserContext。
     */
    private Set<Long> resolveReceivers(HazardEvent event) {

        Set<Long> receivers = new LinkedHashSet<>();

        switch (event.eventType()) {

            // 派发：通知被派发的班组长
            case HazardEventType.DISPATCHED -> {
                if (event.assigneeUserId() != null
                        && event.assigneeTeamId() != null) {
                    Long leader =
                            notificationMapper.findActiveTeamLeader(
                                    event.projectId(),
                                    event.assigneeTeamId(),
                                    event.assigneeUserId()
                            );

                    addReceiver(receivers, leader);
                }
            }

            // 整改：通知安全员、监理和原派发人
            case HazardEventType.RECTIFIED -> {
                receivers.addAll(
                        notificationMapper.findActiveUsersByRoles(
                                event.projectId(),
                                List.of(
                                        ProjectMember.ROLE_SAFETY,
                                        ProjectMember.ROLE_SUPERVISOR
                                )
                        )
                );

                if (event.dispatchOperatorId() != null) {

                    receivers.addAll(
                            notificationMapper.findActiveUsersByIds(
                                    event.projectId(),
                                    List.of(event.dispatchOperatorId())
                            )
                    );
                }
            }

            // 驳回：通知当前责任班组长
            case HazardEventType.REJECTED -> {

                if (event.assigneeUserId() != null
                        && event.assigneeTeamId() != null) {

                    Long leader =
                            notificationMapper.findActiveTeamLeader(
                                    event.projectId(),
                                    event.assigneeTeamId(),
                                    event.assigneeUserId()
                            );

                    addReceiver(receivers, leader);
                }
            }

            // 闭环：通知上报人和最近整改提交人
            case HazardEventType.CLOSED -> {
                List<Long> users = new ArrayList<>();

                addReceiver(users, event.reportUserId());
                addReceiver(users, event.rectifyOperatorId());

                if (!users.isEmpty()) {

                    receivers.addAll(
                            notificationMapper.findActiveUsersByIds(
                                    event.projectId(),
                                    users
                            )
                    );
                }
            }

            // 逾期：项目经理、安全员、责任班组长
            case HazardEventType.OVERDUE -> {
                receivers.addAll(
                        notificationMapper.findActiveUsersByRoles(
                                event.projectId(),
                                List.of(
                                        ProjectMember.ROLE_MANAGER,
                                        ProjectMember.ROLE_SAFETY
                                )
                        )
                );

                if (event.assigneeUserId() != null
                        && event.assigneeTeamId() != null) {
                    Long leader =
                            notificationMapper.findActiveTeamLeader(
                                    event.projectId(),
                                    event.assigneeTeamId(),
                                    event.assigneeUserId()
                            );

                    addReceiver(receivers, leader);
                }
            }

            default -> throw new IllegalArgumentException(
                    "不支持的隐患事件类型：" + event.eventType()
            );
        }

        receivers.remove(null);

        return receivers;
    }

    /**
     * 构造不同事件的通知内容。
     */
    private NotificationTemplate buildTemplate(HazardEvent event) {

        String hazardNo = safe(event.hazardNo(), "未知编号");
        String title = safe(event.title(), "隐患");

        String prefix = "隐患 " + hazardNo + "（" + title + "）";

        return switch (event.eventType()) {
            case HazardEventType.DISPATCHED -> {
                String deadline = event.deadline() == null
                        ? "请查看项目整改期限"
                        : event.deadline().format(TIME_FORMAT);

                yield new NotificationTemplate(
                        TYPE_DISPATCHED,
                        "有新的隐患需要整改：" + hazardNo,
                        prefix + " 已派发至你的班组，请于 "
                                + deadline + " 前完成整改。"
                );
            }

            case HazardEventType.RECTIFIED ->
                    new NotificationTemplate(
                            TYPE_RECTIFIED,
                            "隐患已提交整改：" + hazardNo,
                            prefix + " 已提交第 "
                                    + event.rectifyRound()
                                    + " 轮整改，请及时复查。"
                    );

            case HazardEventType.REJECTED ->
                    new NotificationTemplate(
                            TYPE_REJECTED,
                            "整改未通过：" + hazardNo,
                            prefix + " 的整改未通过复查，请重新整改。"
                    );

            case HazardEventType.CLOSED ->
                    new NotificationTemplate(
                            TYPE_CLOSED,
                            "隐患已闭环：" + hazardNo,
                            prefix + " 已通过复查，隐患闭环完成。"
                    );

            case HazardEventType.OVERDUE ->
                    new NotificationTemplate(
                            TYPE_OVERDUE,
                            "隐患已逾期：" + hazardNo,
                            prefix + " 已超过整改期限，请尽快处理。"
                    );

            default -> throw new IllegalArgumentException(
                    "未知事件类型：" + event.eventType()
            );
        };
    }

    /**
     * 基础事件合法性校验。
     */
    private void validateEvent(HazardEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("HazardEvent 不能为空");
        }

        if (event.eventId() == null
                || event.eventId().isBlank()
                || event.eventId().length() > 75) {

            throw new IllegalArgumentException("eventId 不合法");
        }

        if (event.projectId() == null || event.hazardId() == null) {
            throw new IllegalArgumentException("projectId 或 hazardId 不能为空");
        }

        if (event.eventType() == null || event.eventType().isBlank()) {
            throw new IllegalArgumentException("eventType 不能为空");
        }
    }

    private void addReceiver(Set<Long> receivers, Long userId) {
        if (userId != null) {
            receivers.add(userId);
        }
    }

    private void addReceiver(List<Long> receivers, Long userId) {
        if (userId != null) {
            receivers.add(userId);
        }
    }

    private String safe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private record NotificationTemplate(
            String type,
            String title,
            String content
    ) {}

    // ==================== 以下是用户通知查询接口的业务方法 ====================

    /**
     * 通知分页。
     */
    public PageResult<NotifyVO> page(
            PageQuery query,
            Long receiverId,
            Long projectId
    ) {
        Page<NotifyVO> page = new Page<>(
                query.pageNumOrDefault(),
                query.pageSizeOrDefault()
        );
        Page<NotifyVO> result =
                notificationMapper.selectMyPage(
                        page,
                        receiverId,
                        projectId
                );
        return PageResult.of(result);
    }

    /**
     * 未读数量。
     */
    public long unreadCount(Long receiverId, Long projectId) {
        return notificationMapper.countUnread(
                receiverId,
                projectId
        );
    }

    /**
     * 标记一条通知已读。
     */
    public void markRead(Long notificationId, Long receiverId) {
        if (notificationId == null) {
            throw new IllegalArgumentException("通知 ID 不能为空");
        }
        notificationMapper.markRead(
                notificationId,
                receiverId
        );
    }

    /**
     * 全部标记已读。
     */
    public void markAllRead(Long receiverId, Long projectId) {
        notificationMapper.markAllRead(
                receiverId,
                projectId
        );
    }
}