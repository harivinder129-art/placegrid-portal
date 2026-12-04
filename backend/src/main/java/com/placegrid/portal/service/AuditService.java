package com.placegrid.portal.service;

import com.placegrid.portal.domain.entity.AuditLog;
import com.placegrid.portal.domain.entity.User;
import com.placegrid.portal.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final JsonCodec jsonCodec;

    public AuditService(AuditLogRepository auditLogRepository, JsonCodec jsonCodec) {
        this.auditLogRepository = auditLogRepository;
        this.jsonCodec = jsonCodec;
    }

    @Transactional
    public void log(User actor, String action, String entityType, Long entityId, Object details) {
        log(actor != null ? actor.getId() : null,
                actor != null ? actor.getEmail() : "system@placegrid.edu",
                action, entityType, entityId, details);
    }

    @Transactional
    public void log(Long actorUserId, String actorEmail, String action, String entityType, Long entityId, Object details) {
        AuditLog entry = new AuditLog();
        entry.setActorUserId(actorUserId);
        entry.setActorEmail(actorEmail != null ? actorEmail : "system@placegrid.edu");
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetailsJson(details != null ? jsonCodec.toJson(details) : null);
        auditLogRepository.save(entry);
    }
}
