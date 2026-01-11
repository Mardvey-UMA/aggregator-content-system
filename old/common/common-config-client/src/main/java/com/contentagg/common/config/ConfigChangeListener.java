package com.contentagg.common.config;

import java.util.List;

/**
 * Functional interface for listening to configuration changes.
 * <p>
 * Implementations of this interface are notified whenever the Config Client
 * detects a change in the source configuration. This allows parser services
 * to react to configuration updates in real-time.
 * <p>
 * Example usage:
 * <pre>
 * ConfigClient client = new ConfigClient(properties);
 * client.addChangeListener(newConfigs -> {
 *     log.info("Configuration changed, restarting parsers");
 *     restartParsers(newConfigs);
 * });
 * </pre>
 * <p>
 * Note: Listener implementations should be fast and non-blocking.
 * Long-running operations should be executed asynchronously.
 */
@FunctionalInterface
public interface ConfigChangeListener {

    /**
     * Called when configuration changes are detected.
     * <p>
     * This method is invoked on a separate virtual thread and should not throw exceptions.
     * Any exceptions thrown will be caught and logged by the Config Client.
     *
     * @param newConfigs the new configuration, never null but may be empty
     */
    void onConfigChanged(List<SourceConfig> newConfigs);
}
