package com.contentagg.habr;

import com.contentagg.habr.service.SourceManager;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;

/**
 * Test configuration that mocks SourceManager to avoid Config Service dependency.
 */
@TestConfiguration
public class HabrTestConfig {

    @MockBean
    public SourceManager sourceManager;  // Mock to prevent startup issues
}
