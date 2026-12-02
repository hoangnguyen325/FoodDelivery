package com.fooddelivery.service;

import com.fooddelivery.dto.LocationMessage;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TrackingService {

    private final Map<Long, LocationMessage> latestOrderLocations = new ConcurrentHashMap<>();

    public LocationMessage updateDriverLocation(Long orderId, Long driverId, Double lat, Double lng) {
        LocationMessage location = new LocationMessage();
        location.setType("DRIVER_LOCATION");
        location.setOrderId(orderId);
        location.setDriverId(driverId);
        location.setLat(lat);
        location.setLng(lng);
        location.setTimestamp(Instant.now().toString());
        latestOrderLocations.put(orderId, location);
        return location;
    }

    public Optional<LocationMessage> getLatestLocation(Long orderId) {
        return Optional.ofNullable(latestOrderLocations.get(orderId));
    }

    public void clearOrderLocation(Long orderId) {
        latestOrderLocations.remove(orderId);
    }
}
