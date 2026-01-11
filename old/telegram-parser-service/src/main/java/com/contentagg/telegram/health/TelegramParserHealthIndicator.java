package com.contentagg.telegram.health;

import com.contentagg.telegram.service.ChannelManager;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
public class TelegramParserHealthIndicator implements HealthIndicator {

    private final ChannelManager channelManager;

    public TelegramParserHealthIndicator(ChannelManager channelManager) {
        this.channelManager = channelManager;
    }

    @Override
    public Health health() {
        int activeChannels = channelManager.getActiveChannelCount();

        return Health.up()
                .withDetail("service", "telegram-parser")
                .withDetail("activeChannels", activeChannels)
                .build();
    }
}
