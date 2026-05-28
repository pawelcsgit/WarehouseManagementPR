package com.project.warehouse.admin.time.application;

import com.project.warehouse.admin.time.dto.TimeStatusResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class TimeService {

    private final ZoneId zoneId;
    private final Clock systemClock;
    private final AtomicReference<Clock> overrideClock = new AtomicReference<>();

    public TimeService(@Value("${warehouse.time.default-zone:}") String configuredZoneId) {
        this.zoneId = (configuredZoneId == null || configuredZoneId.isBlank())
                ? ZoneId.systemDefault()
                : ZoneId.of(configuredZoneId);
        this.systemClock = Clock.system(this.zoneId);
    }

    public LocalDate nowDate() {
        return LocalDate.now(currentClock());
    }

    public LocalDateTime nowDateTime() {
        return LocalDateTime.now(currentClock());
    }

    public void setOverride(LocalDate date) {
        setOverride(date.atStartOfDay());
    }

    public void setOverride(LocalDateTime dateTime) {
        overrideClock.set(Clock.fixed(dateTime.atZone(zoneId).toInstant(), zoneId));
    }

    public void clearOverride() {
        overrideClock.set(null);
    }

    public boolean isOverrideActive() {
        return overrideClock.get() != null;
    }

    public TimeStatusResponse getStatus() {
        return new TimeStatusResponse(
                nowDateTime(),
                nowDate(),
                isOverrideActive(),
                isOverrideActive() ? "OVERRIDE" : "SYSTEM",
                zoneId.getId()
        );
    }

    private Clock currentClock() {
        Clock override = overrideClock.get();
        return override != null ? override : systemClock;
    }
}
