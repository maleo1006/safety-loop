package com.anxun.safetyloop.config;

import com.anxun.safetyloop.security.UserContext;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 审计字段自动填充：createdAt / updatedAt / createdBy / updatedBy。
 * 好处是业务代码里永远不写 new Date()，也不会漏填操作人。
 */
@Component
public class AuditMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        strictInsertFill(metaObject, "createdAt", LocalDateTime.class, now);
        strictInsertFill(metaObject, "updatedAt", LocalDateTime.class, now);
        Long uid = UserContext.getUserId();
        if (uid != null) {
            strictInsertFill(metaObject, "createdBy", Long.class, uid);
            strictInsertFill(metaObject, "updatedBy", Long.class, uid);
        }
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        strictUpdateFill(metaObject, "updatedAt", LocalDateTime.class, LocalDateTime.now());
        Long uid = UserContext.getUserId();
        if (uid != null) {
            strictUpdateFill(metaObject, "updatedBy", Long.class, uid);
        }
    }
}
