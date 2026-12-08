package com.indocampas.indoestate.admin.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.indocampas.indoestate.notifications.NotificationRepository;
import com.indocampas.indoestate.properties.repository.PropertyRepository;
import com.indocampas.indoestate.users.model.UserRole;
import com.indocampas.indoestate.users.repository.UserRepository;
import com.indocampas.indoestate.workflows.repository.WorkflowRecordRepository;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final UserRepository users;
    private final PropertyRepository properties;
    private final WorkflowRecordRepository workflows;
    private final NotificationRepository notifications;

    public AdminController(UserRepository users, PropertyRepository properties,
            WorkflowRecordRepository workflows, NotificationRepository notifications) {
        this.users = users;
        this.properties = properties;
        this.workflows = workflows;
        this.notifications = notifications;
    }

    @GetMapping("/summary")
    public Map<String, Long> summary() {
        Map<String, Long> m = new LinkedHashMap<>();
        m.put("totalUsers", users.count());
        m.put("activeUsers", users.countByActive(true));
        m.put("buyers", users.countByRole(UserRole.BUYER));
        m.put("sellers", users.countByRole(UserRole.SELLER));
        m.put("totalProperties", properties.count());
        m.put("pendingVerification", properties.countByStatus("PENDING_VERIFICATION"));
        m.put("verifiedProperties", properties.countByStatus("VERIFIED") + properties.countByStatus("PUBLISHED"));
        m.put("rejectedProperties", properties.countByStatus("REJECTED"));
        m.put("openEnquiries", workflows.countByKindAndStatus("ENQUIRY", "OPEN"));
        m.put("totalEnquiries", workflows.countByKind("ENQUIRY"));
        m.put("siteVisits", workflows.countByKind("SITE_VISIT"));
        m.put("purchases", workflows.countByKind("PURCHASE"));
        m.put("unreadNotifications", notifications.countByAdminTrueAndReadFalse());
        return m;
    }
}
