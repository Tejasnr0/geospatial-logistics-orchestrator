package com.example.geospatial.logistics.api;

import com.example.geospatial.logistics.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import java.util.Map;

@Controller
@RequiredArgsConstructor
@Slf4j
public class DriverActionController {

    private final OrderService orderService;
    private final SimpMessagingTemplate messagingTemplate;

    /*
     * Drivers will send a WebSocket message to /app/order/accept
     * Expected payload format: {"orderId": "xyz", "driverId": "driver-123"}
     */
    @MessageMapping("/order/accept")
    public void handleOrderAcceptance(Map<String, String> payload) {
        String orderId = payload.get("orderId");
        String driverId = payload.get("driverId");

        boolean success = orderService.acceptOrder(orderId, driverId);

        String destination = "/topic/driver/" + driverId;
        if (success) {
            // Notify the winning driver
            messagingTemplate.convertAndSend(destination, "{\"orderId\":\"" + orderId + "\", \"status\":\"SUCCESS\"}");
        } else {
            // Notify the losing driver
            messagingTemplate.convertAndSend(destination, "{\"orderId\":\"" + orderId + "\", \"status\":\"ALREADY_TAKEN\"}");
        }
    }
}