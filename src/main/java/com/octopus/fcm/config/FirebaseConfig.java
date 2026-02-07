package com.octopus.fcm.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

@Configuration
@Slf4j
public class FirebaseConfig {

    @Value("${fcm.credential-json:}")
    private String credentialJson;

    @Value("${fcm.credential-path:}")
    private String credentialPath;

    @Bean
    public FirebaseApp firebaseApp() throws IOException {
        if (FirebaseApp.getApps().isEmpty()) {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(loadCredentials())
                    .build();
            
            FirebaseApp app = FirebaseApp.initializeApp(options);
            log.info("Firebase Admin SDK initialized successfully");
            return app;
        }
        return FirebaseApp.getInstance();
    }

    @Bean
    public FirebaseMessaging firebaseMessaging(FirebaseApp firebaseApp) {
        return FirebaseMessaging.getInstance(firebaseApp);
    }

    private GoogleCredentials loadCredentials() throws IOException {
        // Try credential JSON first (from environment variable)
        if (credentialJson != null && !credentialJson.isEmpty()) {
            try (InputStream serviceAccount = new ByteArrayInputStream(credentialJson.getBytes())) {
                log.info("Loading Firebase credentials from environment variable");
                return GoogleCredentials.fromStream(serviceAccount);
            }
        }
        // Try credential path (file path)
        else if (credentialPath != null && !credentialPath.isEmpty()) {
            Resource resource = new FileSystemResource(credentialPath);
            try (InputStream serviceAccount = resource.getInputStream()) {
                log.info("Loading Firebase credentials from file: {}", credentialPath);
                return GoogleCredentials.fromStream(serviceAccount);
            }
        }
        // Try classpath resource
        else {
            Resource resource = new ClassPathResource("firebase-service-account.json");
            if (resource.exists()) {
                try (InputStream serviceAccount = resource.getInputStream()) {
                    log.info("Loading Firebase credentials from classpath");
                    return GoogleCredentials.fromStream(serviceAccount);
                }
            }
        }

        throw new IOException("Firebase credentials not found. Please set FCM_CREDENTIAL_JSON or FCM_CREDENTIAL_PATH");
    }
}
