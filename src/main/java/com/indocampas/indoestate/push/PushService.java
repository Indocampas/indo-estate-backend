// package com.indocampas.indoestate.push;

// import java.io.ByteArrayInputStream;
// import java.io.FileInputStream;
// import java.io.InputStream;
// import java.nio.charset.StandardCharsets;
// import java.util.ArrayList;
// import java.util.Collection;
// import java.util.LinkedHashMap;
// import java.util.List;
// import java.util.Map;
// import java.util.concurrent.ExecutorService;
// import java.util.concurrent.Executors;
// import java.util.stream.Collectors;

// import org.slf4j.Logger;
// import org.slf4j.LoggerFactory;
// import org.springframework.beans.factory.annotation.Value;
// import org.springframework.stereotype.Service;

// import com.google.auth.oauth2.GoogleCredentials;
// import com.google.firebase.FirebaseApp;
// import com.google.firebase.FirebaseOptions;
// import com.google.firebase.messaging.AndroidConfig;
// import com.google.firebase.messaging.AndroidConfig.Priority;
// import com.google.firebase.messaging.BatchResponse;
// import com.google.firebase.messaging.FirebaseMessaging;
// import com.google.firebase.messaging.MessagingErrorCode;
// import com.google.firebase.messaging.MulticastMessage;
// import com.google.firebase.messaging.SendResponse;
// import com.google.firebase.messaging.AndroidNotification;

// @Service
// public class PushService {

//     private static final Logger log = LoggerFactory.getLogger(PushService.class);

//     private final DeviceTokenRepository tokens;
//     private final ExecutorService executor = Executors.newFixedThreadPool(2);
//     private final boolean enabled;

//     public PushService(DeviceTokenRepository tokens,
//             @Value("${app.fcm.credentials-file:}") String credentialsFile,
//             @Value("${app.fcm.credentials-json:}") String credentialsJson) {
//         this.tokens = tokens;
//         boolean ok = false;
//         try {
//             if (!FirebaseApp.getApps().isEmpty()) {
//                 ok = true;
//             } else {
//                 InputStream in = null;
//                 if (credentialsJson != null && !credentialsJson.isBlank()) {
//                     in = new ByteArrayInputStream(credentialsJson.getBytes(StandardCharsets.UTF_8));
//                 } else if (credentialsFile != null && !credentialsFile.isBlank()) {
//                     in = new FileInputStream(credentialsFile.trim());
//                 } else if (System.getenv("GOOGLE_APPLICATION_CREDENTIALS") != null) {
//                     in = new FileInputStream(System.getenv("GOOGLE_APPLICATION_CREDENTIALS"));
//                 }
//                 if (in != null) {
//                     try (InputStream stream = in) {
//                         FirebaseApp.initializeApp(FirebaseOptions.builder()
//                                 .setCredentials(GoogleCredentials.fromStream(stream))
//                                 .build());
//                     }
//                     ok = true;
//                 }
//             }
//         } catch (Exception e) {
//             log.error("Firebase could not be initialised - push notifications are disabled", e);
//         }
//         this.enabled = ok;
//         log.info(enabled ? "FCM push notifications enabled"
//                 : "FCM push disabled (set app.fcm.credentials-file to your Firebase service-account JSON)");
//     }

//     public boolean isEnabled() {
//         return enabled;
//     }

//     public void sendToUser(String email, String title, String body, Map<String, String> data) {
//         if (!enabled || email == null || email.isBlank())
//             return;
//         dispatch(() -> tokens.findByUserEmail(email), title, body, data);
//     }

//     public void sendToUsers(Collection<String> emails, String title, String body, Map<String, String> data) {
//         if (!enabled || emails == null || emails.isEmpty())
//             return;
//         dispatch(() -> tokens.findByUserEmailIn(emails), title, body, data);
//     }

//     public void sendToAdmins(String title, String body, Map<String, String> data) {
//         if (!enabled)
//             return;
//         dispatch(() -> tokens.findByRole("ADMIN"), title, body, data);
//     }

//     private void dispatch(java.util.function.Supplier<List<DeviceToken>> source, String title, String body,
//             Map<String, String> data) {
//         executor.submit(() -> {
//             try {
//                 List<String> list = source.get().stream().map(DeviceToken::getToken).distinct()
//                         .collect(Collectors.toList());
//                 for (int i = 0; i < list.size(); i += 500) {
//                     send(list.subList(i, Math.min(list.size(), i + 500)), title, body, data);
//                 }
//             } catch (Exception e) {
//                 log.warn("Push dispatch failed: {}", e.getMessage());
//             }
//         });
//     }

//     private void send(List<String> batch, String title, String body, Map<String, String> data)
//             throws Exception {
//         if (batch.isEmpty())
//             return;
//         Map<String, String> payload = new LinkedHashMap<>();
//         if (data != null)
//             data.forEach((k, v) -> {
//                 if (k != null && v != null)
//                     payload.put(k, v);
//             });
//         payload.put("title", title == null ? "" : title);
//         payload.put("body", body == null ? "" : body);

//         // MulticastMessage message = MulticastMessage.builder()
//         // .addAllTokens(batch)
//         // .setNotification(com.google.firebase.messaging.Notification.builder()
//         // .setTitle(title).setBody(body).build())
//         // .putAllData(payload)
//         // .setAndroidConfig(AndroidConfig.builder().setPriority(Priority.HIGH).build())
//         // .build();

//         MulticastMessage message = MulticastMessage.builder()
//                 .addAllTokens(batch)
//                 .setNotification(
//                         com.google.firebase.messaging.Notification.builder()
//                                 .setTitle(title)
//                                 .setBody(body)
//                                 .build())
//                 .putAllData(payload)
//                 .setAndroidConfig(
//                         AndroidConfig.builder()
//                                 .setPriority(Priority.HIGH)
//                                 .setNotification(
//                                         AndroidNotification.builder()
//                                                 .setChannelId("indo_estate_alerts_v2")
//                                                 .setSound("default")
//                                                 .build())
//                                 .build())
//                 .build();

//         BatchResponse response = FirebaseMessaging.getInstance().sendEachForMulticast(message);
//         List<SendResponse> results = response.getResponses();
//         List<String> dead = new ArrayList<>();
//         for (int i = 0; i < results.size(); i++) {
//             SendResponse r = results.get(i);
//             if (!r.isSuccessful() && r.getException() != null
//                     && r.getException().getMessagingErrorCode() != null) {
//                 MessagingErrorCode code = r.getException().getMessagingErrorCode();
//                 // if (code == MessagingErrorCode.UNREGISTERED || code ==
//                 // MessagingErrorCode.INVALID_ARGUMENT
//                 // || code == MessagingErrorCode.SENDER_ID_MISMATCH)
//                 // dead.add(batch.get(i));
//                 if (code == MessagingErrorCode.UNREGISTERED) {
//                     dead.add(batch.get(i));
//                 }
//             }
//         }
//         dead.forEach(tokens::deleteByToken);
//         log.debug("Push sent: {} ok, {} failed, {} stale tokens removed", response.getSuccessCount(),
//                 response.getFailureCount(), dead.size());
//     }
// }

package com.indocampas.indoestate.push;

import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.AndroidConfig;
import com.google.firebase.messaging.AndroidConfig.Priority;
import com.google.firebase.messaging.AndroidNotification;
import com.google.firebase.messaging.ApnsConfig;
import com.google.firebase.messaging.Aps;
import com.google.firebase.messaging.BatchResponse;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.MulticastMessage;
import com.google.firebase.messaging.SendResponse;
import com.google.firebase.messaging.WebpushConfig;
import com.google.firebase.messaging.WebpushFcmOptions;

@Service
public class PushService {

    private static final Logger log = LoggerFactory.getLogger(PushService.class);

    private final DeviceTokenRepository tokens;
    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private final boolean enabled;
    private final String webUrl;

    public PushService(DeviceTokenRepository tokens,
            @Value("${app.fcm.credentials-file:}") String credentialsFile,
            @Value("${app.fcm.credentials-json:}") String credentialsJson,
            @Value("${app.web.url:}") String webUrl) {
        this.tokens = tokens;
        this.webUrl = webUrl == null ? "" : webUrl.trim();
        boolean ok = false;
        try {
            if (!FirebaseApp.getApps().isEmpty()) {
                ok = true;
            } else {
                InputStream in = null;
                if (credentialsJson != null && !credentialsJson.isBlank()) {
                    in = new ByteArrayInputStream(credentialsJson.getBytes(StandardCharsets.UTF_8));
                } else if (credentialsFile != null && !credentialsFile.isBlank()) {
                    in = new FileInputStream(credentialsFile.trim());
                } else if (System.getenv("GOOGLE_APPLICATION_CREDENTIALS") != null) {
                    in = new FileInputStream(System.getenv("GOOGLE_APPLICATION_CREDENTIALS"));
                }
                if (in != null) {
                    try (InputStream stream = in) {
                        FirebaseApp.initializeApp(FirebaseOptions.builder()
                                .setCredentials(GoogleCredentials.fromStream(stream))
                                .build());
                    }
                    ok = true;
                }
            }
        } catch (Exception e) {
            log.error("Firebase could not be initialised - push notifications are disabled", e);
        }
        this.enabled = ok;
        if (enabled) {
            log.info("FCM push notifications ENABLED");
        } else {
            log.warn("FCM push notifications DISABLED. Set app.fcm.credentials-file (Firebase service-account "
                    + "JSON of project indoestate-7e3ca) in application.properties, then restart.");
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public long deviceCount() {
        return tokens.count();
    }

    public void sendToUser(String email, String title, String body, Map<String, String> data) {
        if (!guard() || email == null || email.isBlank())
            return;
        dispatch(() -> tokens.findByUserEmail(email), title, body, data);
    }

    public void sendToUsers(Collection<String> emails, String title, String body, Map<String, String> data) {
        if (!guard() || emails == null || emails.isEmpty())
            return;
        dispatch(() -> tokens.findByUserEmailIn(emails), title, body, data);
    }

    public void sendToAdmins(String title, String body, Map<String, String> data) {
        if (!guard())
            return;
        dispatch(() -> tokens.findByRole("ADMIN"), title, body, data);
    }

    public void sendToGuests(String title, String body, Map<String, String> data) {
        if (!guard())
            return;
        dispatch(() -> tokens.findByRole("GUEST"), title, body, data);
    }

    public void sendToAll(String title, String body, Map<String, String> data) {
        if (!guard())
            return;
        dispatch(tokens::findAll, title, body, data);
    }

    public Map<String, Object> stats() {
        List<DeviceToken> all = tokens.findAll();
        Map<String, Long> byRole = all.stream().collect(Collectors.groupingBy(
                t -> t.getRole() == null ? "UNKNOWN" : t.getRole(), TreeMap::new, Collectors.counting()));
        Map<String, Long> byPlatform = all.stream().collect(Collectors.groupingBy(
                t -> t.getPlatform() == null ? "unknown" : t.getPlatform(), TreeMap::new, Collectors.counting()));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("fcmEnabled", enabled);
        m.put("totalDevices", all.size());
        m.put("byRole", byRole);
        m.put("byPlatform", byPlatform);
        return m;
    }

    private boolean guard() {
        if (!enabled) {
            log.warn("Push skipped: FCM is not configured on the server (app.fcm.credentials-file).");
        }
        return enabled;
    }

    private void dispatch(Supplier<List<DeviceToken>> source, String title, String body,
            Map<String, String> data) {
        executor.submit(() -> {
            try {
                List<String> list = source.get().stream().map(DeviceToken::getToken).distinct()
                        .collect(Collectors.toList());
                if (list.isEmpty()) {
                    log.info("Push: no registered devices for this audience, nothing sent.");
                    return;
                }
                for (int i = 0; i < list.size(); i += 500) {
                    send(list.subList(i, Math.min(list.size(), i + 500)), title, body, data);
                }
            } catch (Exception e) {
                log.warn("Push dispatch failed: {}", e.toString());
            }
        });
    }

    private void send(List<String> batch, String title, String body, Map<String, String> data)
            throws Exception {
        if (batch.isEmpty())
            return;

        Map<String, String> payload = new LinkedHashMap<>();
        if (data != null)
            data.forEach((k, v) -> {
                if (k != null && v != null)
                    payload.put(k, v);
            });
        payload.put("title", title == null ? "" : title);
        payload.put("body", body == null ? "" : body);

        WebpushConfig.Builder web = WebpushConfig.builder().putHeader("Urgency", "high");
        if (webUrl.startsWith("https://")) {
            web.setFcmOptions(WebpushFcmOptions.withLink(webUrl));
        }

        MulticastMessage message = MulticastMessage.builder()
                .addAllTokens(batch)
                .setNotification(com.google.firebase.messaging.Notification.builder()
                        .setTitle(title)
                        .setBody(body)
                        .build())
                .putAllData(payload)
                .setAndroidConfig(AndroidConfig.builder()
                        .setPriority(Priority.HIGH)
                        .setTtl(24L * 60 * 60 * 1000)
                        .setNotification(AndroidNotification.builder()
                                .setChannelId("indo_estate_alerts_v2")
                                .setSound("default")
                                .build())
                        .build())
                .setWebpushConfig(web.build())
                .setApnsConfig(ApnsConfig.builder()
                        .setAps(Aps.builder().setSound("default").build())
                        .build())
                .build();

        BatchResponse response = FirebaseMessaging.getInstance().sendEachForMulticast(message);
        List<SendResponse> results = response.getResponses();
        List<String> dead = new ArrayList<>();
        for (int i = 0; i < results.size(); i++) {
            SendResponse r = results.get(i);
            if (r.isSuccessful())
                continue;
            MessagingErrorCode code = r.getException() == null ? null
                    : r.getException().getMessagingErrorCode();
            log.warn("Push failed for one device: code={} message={}", code,
                    r.getException() == null ? "?" : r.getException().getMessage());
            if (code == MessagingErrorCode.UNREGISTERED) {
                dead.add(batch.get(i));
            }
        }
        dead.forEach(tokens::deleteByToken);
        log.info("Push sent: {} ok, {} failed, {} stale tokens removed", response.getSuccessCount(),
                response.getFailureCount(), dead.size());
    }
}