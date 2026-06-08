package com.example.geospatial.logistics.api;

import com.example.geospatial.logistics.service.NotificationService;
import com.example.geospatial.logistics.service.SpatialService;

import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/delivery")
@RequiredArgsConstructor
@Slf4j
public class DeliveryController {

    private final SpatialService spatialService;
    private final NotificationService notificationService;

    @GetMapping("/match")
    public ResponseEntity<List<String>> findDrivers(
            @RequestParam double lat,
            @RequestParam double lon) {
        
        log.info("Received delivery match request at location: [{}, {}]", lat, lon);

        // 1. Generate a mock Order ID for tracking
        String dummyOrderId = UUID.randomUUID().toString();
        
        // 2. Query Redis for drivers within a 3.0 KM radius
        // Search for drivers within a 3.0 KM radius
        List<String> nearbyDrivers = spatialService.findNearestDrivers(lat, lon, 3.0);
        
        // 3. Directly broadcast live alerts to those drivers over WebSockets!
        if (!nearbyDrivers.isEmpty()) {
            notificationService.notifyNearestDrivers(nearbyDrivers, dummyOrderId);
        }
      
        return ResponseEntity.ok(nearbyDrivers);
    }
}