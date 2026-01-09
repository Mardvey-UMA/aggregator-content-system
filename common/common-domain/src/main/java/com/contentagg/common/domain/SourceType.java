package com.contentagg.common.domain;

/**
 * Enumeration of supported content source types.
 * Used by Config Service and parser services to identify content sources.
 */
public enum SourceType {
    /**
     * Telegram channel as a content source
     */
    TELEGRAM_CHANNEL,

    /**
     * Habr.com company blog
     */
    HABR_COMPANY,

    /**
     * Habr.com user articles
     */
    HABR_USER,

    /**
     * Habr.com hub (topic-based)
     */
    HABR_HUB,

    /**
     * VC.ru news section
     */
    VCRU_NEWS,

    /**
     * VC.ru articles
     */
    VCRU_ARTICLE,

    /**
     * RSS/Atom feed
     */
    RSS_FEED
}
