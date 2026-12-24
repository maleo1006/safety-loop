package com.anxun.safetyloop.messaging.event;

import java.time.LocalDateTime;

public record HazardEvent(
        String eventId,
        String eventType,
        Long projectId,
        Long hazardId,
        String hazardNo,
        String title,
        Integer status,
        Integer rectifyRound,
        LocalDateTime deadline,
        Long actorUserId,
        Long reportUserId,
        Long assigneeUserId,
        Long assigneeTeamId,
        Long dispatchOperatorId,
        Long rectifyOperatorId,
        LocalDateTime occurredAt
) {}
