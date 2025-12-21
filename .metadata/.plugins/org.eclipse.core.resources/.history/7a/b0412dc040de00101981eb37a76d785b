package com.glassshop.ai.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.glassshop.ai.entity.AuditLog;
import com.glassshop.ai.repository.AuditLogRepository;

@RestController
@RequestMapping("/audit")
@PreAuthorize("hasRole('ADMIN')")
public class AuditController {

    @Autowired
    private AuditLogRepository auditLogRepository;

    @GetMapping("/recent")
    public List<AuditLog> recentLogs() {
//        return auditLogRepository.findTop10ByOrderByTimestampDesc();
    	List<AuditLog> logs = auditLogRepository.findTop10ByOrderByTimestampDesc();
        System.out.println("AUDIT SIZE = " + logs.size());
        return logs;
    }
}
