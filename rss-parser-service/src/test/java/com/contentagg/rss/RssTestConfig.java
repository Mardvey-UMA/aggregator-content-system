package com.contentagg.rss;

import com.contentagg.rss.service.FeedManager;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;

/**
 * Test configuration that mocks FeedManager to avoid Config Service dependency.
 */
@TestConfiguration
public class RssTestConfig {

    @MockBean
    public FeedManager feedManager;  // Mock to prevent startup issues
}
