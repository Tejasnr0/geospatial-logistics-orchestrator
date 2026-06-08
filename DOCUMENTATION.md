# Comprehensive Technical Documentation

## 1. Introduction
The **Geospatial Logistics Orchestrator** is built to handle the rigorous demands of modern delivery and ride-sharing networks. This document details the internal module behavior, API contracts, and concurrency handling mechanisms.

---

## 2. Core Modules & Engineering Decisions

### 2.1. Ingestion Pipeline (Apache Kafka)
To prevent the application server from being overwhelmed by simultaneous HTTP requests from thousands of drivers, all telemetry is pushed through Kafka.
* **Topic:** `telemetry-events`
* **Partitioning:** Data is partitioned by `driverId`. This ensures that coordinate updates for a specific driver are always processed sequentially by the consumer, eliminating out-of-order coordinate anomalies.

### 2.2. Spatial Indexing (Redis GEO)
Relational databases degrade under high-frequency `UPDATE` operations. Instead, active driver locations are maintained in Redis.
* **Mechanism:** Uses Redis `GEOADD` to store longitude/latitude pairs mapped to a `driverId`.
* **Querying:** Uses `GEOSEARCH` to find drivers within a specific radius (e.g., 5 kilometers) of a pickup location in sub-millisecond timeframes.

### 2.3. Distributed Booking Engine (Redis Locks)
**The Problem:** In a high-concurrency environment, multiple dispatch algorithms might attempt to assign the same nearby driver to two different orders simultaneously (Double-booking).
**The Solution:**
* Before assignment, the system requests a distributed lock via Redis (using SETNX or Redisson). 
* Lock Key Pattern: `lock:driver:{driverId}`
* If the lock is acquired, the assignment proceeds, and the driver is marked as `UNAVAILABLE`.
* If the lock fails, the dispatch algorithm immediately skips to the next available driver in the spatial radius.

---

## 3. API Reference

### 3.1. REST Endpoints

#### Ingest Location
* **POST** `/api/v1/telemetry/ingest`
* **Description:** Pushes a location update to the Kafka topic.
* **Body:**
    ```json
    {
      "driverId": "string",
      "lat": "double",
      "lng": "double"
    }
    ```

#### Search Nearby Drivers
* **GET** `/api/v1/dispatch/nearby?lat={lat}&lng={lng}&radius={km}`
* **Description:** Queries the Redis GEO index for available drivers.
* **Response:**
    ```json
    [
      {
        "driverId": "DRV-1001",
        "distanceKm": 1.2,
        "status": "AVAILABLE"
      }
    ]
    ```

#### Assign Order
* **POST** `/api/v1/dispatch/assign`
* **Description:** Attempts to acquire a lock and map a driver to an order.
* **Body:**
    ```json
    {
      "orderId": "string",
      "driverId": "string"
    }
    ```
* **Responses:** * `200 OK`: Assigned successfully.
    * `409 Conflict`: Driver lock could not be acquired (already assigned).

### 3.2. WebSocket Streams
* **Endpoint:** `ws://{host}/ws/live-tracking`
* **Description:** Clients can subscribe to this socket to receive real-time JSON payloads whenever the assigned driver's coordinates change in the Kafka stream.

---

## 4. Deployment & Infrastructure

The project utilizes Docker for seamless, isolated environment setups.

### `docker-compose.yml` Overview
The infrastructure stack includes:
1.  **Zookeeper:** Manages Kafka cluster state.
2.  **Kafka Broker:** Handles the high-throughput message streaming.
3.  **Redis:** Serves as the high-speed spatial index and distributed lock manager.

**Network Configuration:**
All containers are deployed on a custom Docker bridge network (`logistics-network`) to ensure secure and isolated inter-container DNS resolution.

### Scaling Considerations
* **Kafka:** Increase partition count on the `telemetry-events` topic to scale consumer throughput horizontally.
* **App Server:** Because the system is stateless (state is managed in Redis and Kafka), multiple instances of the orchestrator can be deployed behind a load balancer without configuration changes.