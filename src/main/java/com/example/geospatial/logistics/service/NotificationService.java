package com.example.geospatial.logistics.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    // Spring's built-in tool to push data over active WebSockets
    private final SimpMessagingTemplate messagingTemplate;

    public void notifyNearestDrivers(List<String> driverIds, String orderId) {
        for (String driverId : driverIds) {
            log.info("Pushing instant WebSocket alert to driver: {} for order: {}", driverId, orderId);
            
            // This sends a private alert to the specific driver's unique topic channel
            String destination = "/topic/driver/" + driverId;
            String message = "{\"orderId\":\"" + orderId + "\", \"status\":\"PINGED\"}";
            
            messagingTemplate.convertAndSend(destination, message);
        }
    }
}