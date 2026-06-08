package com.example.geospatial.logistics.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import com.example.geospatial.logistics.model.TripAssignment;
import com.example.geospatial.logistics.repository.TripAssignmentRepository;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final RedisTemplate<String, String> redisTemplate;
    private final TripAssignmentRepository tripRepository; // Inject the new repo
    
    // GeometryFactory helps us cleanly instantiate spatial Points with correct coordinate systems
    private final GeometryFactory geometryFactory = new GeometryFactory(new PrecisionModel(), 4326);

    private static final String LOCK_PREFIX = "lock:order:";
    private static final String ORDER_STATUS_PREFIX = "order:status:";

    public boolean acceptOrder(String orderId, String driverId) {
        String lockKey = LOCK_PREFIX + orderId;
        String statusKey = ORDER_STATUS_PREFIX + orderId;

        log.info("Driver {} is attempting to accept order {}", driverId, orderId);

        /*
         * CRITICAL SYSTEM DESIGN CONCEPT: SETNX (Set if Not Exists)
         * We attempt to acquire a lock for this order ID.
         * If the key already exists, setIfAbsent returns false (Lock acquisition
         * failed).
         * We set an expiration time of 10 seconds to avoid permanent deadlocks if our
         * app crashes.
         */
        Boolean lockAcquired = redisTemplate.opsForValue()
                .setIfAbsent(lockKey, driverId, Duration.ofSeconds(10));

        if (Boolean.TRUE.equals(lockAcquired)) {
            try {
                // Double-check the current state of the order to ensure it hasn't been
                // processed
                String currentStatus = redisTemplate.opsForValue().get(statusKey);

                if (currentStatus == null || currentStatus.equals("PENDING")) {
                    // Update state inside our Hot Store
                    redisTemplate.opsForValue().set(statusKey, "ASSIGNED");
                    redisTemplate.opsForValue().set("order:driver:" + orderId, driverId);
                    // --- NEW PERSISTENCE LAYER LOGIC ---
                    // Let's pretend the match happened around your standard testing point coordinates
                    double mockLon = 77.5946;
                    double mockLat = 12.9716;
                    
                    TripAssignment assignment = TripAssignment.builder()
                            .orderId(orderId)
                            .driverId(driverId)
                            .status("ASSIGNED")
                            .assignmentLocation(geometryFactory.createPoint(new Coordinate(mockLon, mockLat)))
                            .assignedAt(LocalDateTime.now())
                            .build();
                            
                    tripRepository.save(assignment); // Writes permanently to PostgreSQL!
                    // ------------------------------------

                    log.info("🎯 Order {} successfully assigned to driver {}", orderId, driverId);
                    return true;
                }
            } finally {
                // Always release the lock so future state transitions (like "Picked Up") can
                // occur
                // Check if we actually own the lock before deleting it
                //to avoid accidentally deleting someone else's lock if there was a delay and the lock expired
                //*Stop-the-World Garbage Collection (GC) due to network hicups */
                String lockValue = redisTemplate.opsForValue().get(lockKey);
                if (driverId.equals(lockValue)) {
                    redisTemplate.delete(lockKey);
                }
            }
        }

        log.warn("❌ Driver {} failed to acquire lock for order {}. Already taken.", driverId, orderId);
        return false;
    }
}