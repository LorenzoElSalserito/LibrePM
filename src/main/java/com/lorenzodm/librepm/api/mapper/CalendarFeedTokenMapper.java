package com.lorenzodm.librepm.api.mapper;

import com.lorenzodm.librepm.api.dto.response.CalendarFeedTokenResponse;
import com.lorenzodm.librepm.core.entity.CalendarFeedToken;
import org.springframework.stereotype.Component;

@Component
public class CalendarFeedTokenMapper {

    private static final String ICS_FEED_PATH = "/api/calendar/feed/";

    public CalendarFeedTokenResponse toResponse(CalendarFeedToken cft) {
        if (cft == null) return null;
        boolean revoked = cft.getDeletedAt() != null;
        String token = revoked ? null : cft.getToken();
        String feedUrl = token != null ? ICS_FEED_PATH + token + ".ics" : null;
        return new CalendarFeedTokenResponse(
                cft.getId(),
                cft.getUser() != null ? cft.getUser().getId() : null,
                token,
                cft.getIncludedEntityTypes(),
                cft.getDescription(),
                cft.getLastAccessedAt(),
                cft.getCreatedAt(),
                cft.getUpdatedAt(),
                feedUrl,
                revoked
        );
    }
}
