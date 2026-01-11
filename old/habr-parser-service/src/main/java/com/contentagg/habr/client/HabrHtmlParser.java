package com.contentagg.habr.client;

import com.contentagg.habr.client.dto.HabrArticle;
import com.contentagg.habr.client.dto.HabrAuthor;
import com.contentagg.habr.client.dto.HabrLeadData;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Fallback HTML parser for Habr articles using JSoup.
 * 
 * Used when the API is unavailable or returns errors.
 * Parses article pages directly from HTML.
 * 
 * Reference: .claude/context/examples/habr/habr_parser.py lines 239-298
 */
@Component
public class HabrHtmlParser {

    private static final Logger log = LoggerFactory.getLogger(HabrHtmlParser.class);

    private final String userAgent;
    private final int timeout;

    public HabrHtmlParser(
            @Value("${habr.html.user-agent}") String userAgent,
            @Value("${habr.html.timeout}") Duration timeoutDuration) {
        this.userAgent = userAgent;
        this.timeout = (int) timeoutDuration.toMillis();
        log.info("HabrHtmlParser initialized with user-agent: {}", userAgent);
    }

    /**
     * Parse an article page from HTML.
     * 
     * @param url Article URL (e.g., "https://habr.com/ru/articles/123456/")
     * @return Parsed article
     * @throws HabrParseException if parsing fails
     */
    public HabrArticle parseArticlePage(String url) throws HabrParseException {
        log.info("Parsing article from HTML: {}", url);

        try {
            Document doc = Jsoup.connect(url)
                    .userAgent(userAgent)
                    .timeout(timeout)
                    .get();

            HabrArticle article = new HabrArticle();

            // Extract article ID from URL
            String articleId = extractArticleId(url);
            article.setId(articleId);

            // Extract title
            Element titleElement = doc.selectFirst("h1.tm-title, h1.tm-article-title");
            if (titleElement != null) {
                article.setTitle(titleElement.text());
                log.debug("Extracted title: {}", article.getTitle());
            } else {
                log.warn("Title not found for article: {}", url);
            }

            // Extract content (HTML)
            Element contentElement = doc.selectFirst("div.tm-article-body, div.article-formatted-body");
            if (contentElement != null) {
                String contentHtml = contentElement.html();
                article.setTextHtml(contentHtml);
                log.debug("Extracted content: {} characters", contentHtml.length());
            } else {
                log.warn("Content not found for article: {}", url);
            }

            // Extract publication time
            Element timeElement = doc.selectFirst("time");
            if (timeElement != null) {
                String datetime = timeElement.attr("datetime");
                article.setTimePublished(datetime);
                log.debug("Extracted publication time: {}", datetime);
            }

            // Extract author
            Element authorElement = doc.selectFirst("a.tm-user-info__username, a.user-info__nickname");
            if (authorElement != null) {
                HabrAuthor author = new HabrAuthor();
                author.setLogin(authorElement.text());
                String authorUrl = authorElement.attr("href");
                if (authorUrl != null && authorUrl.contains("/users/")) {
                    String alias = authorUrl.substring(authorUrl.lastIndexOf('/') + 1);
                    author.setAlias(alias);
                }
                article.setAuthor(author);
                log.debug("Extracted author: {}", author.getLogin());
            }

            // Extract cover image (lead image)
            Element leadImageElement = doc.selectFirst("img.tm-article-snippet__lead-image, img.article-image");
            if (leadImageElement != null) {
                String imageUrl = leadImageElement.attr("src");
                if (imageUrl != null && !imageUrl.isEmpty()) {
                    HabrLeadData leadData = new HabrLeadData();
                    HabrLeadData.HabrImage image = new HabrLeadData.HabrImage();
                    image.setUrl(normalizeImageUrl(imageUrl));
                    leadData.setImage(image);
                    article.setLeadData(leadData);
                    log.debug("Extracted cover image: {}", image.getUrl());
                }
            }

            log.info("Successfully parsed article: {} - {}", articleId, article.getTitle());
            return article;

        } catch (IOException e) {
            log.error("Failed to fetch or parse article {}: {}", url, e.getMessage(), e);
            throw new HabrParseException("Failed to parse article from " + url, e);
        } catch (Exception e) {
            log.error("Unexpected error parsing article {}: {}", url, e.getMessage(), e);
            throw new HabrParseException("Unexpected error parsing article from " + url, e);
        }
    }

    /**
     * Extract all image URLs from article content.
     * 
     * @param article Article with textHtml content
     * @return List of image URLs
     */
    public List<String> extractImageUrls(HabrArticle article) {
        List<String> imageUrls = new ArrayList<>();

        try {
            // Add cover image if present
            if (article.getLeadData() != null 
                    && article.getLeadData().getImage() != null 
                    && article.getLeadData().getImage().getUrl() != null) {
                imageUrls.add(article.getLeadData().getImage().getUrl());
            }

            // Parse content HTML for images
            if (article.getTextHtml() != null && !article.getTextHtml().isEmpty()) {
                Document doc = Jsoup.parse(article.getTextHtml());
                Elements imgElements = doc.select("img");

                for (Element img : imgElements) {
                    String src = img.attr("src");
                    if (src != null && !src.isEmpty()) {
                        imageUrls.add(normalizeImageUrl(src));
                    }
                }
            }

            log.debug("Extracted {} image URLs from article {}", imageUrls.size(), article.getId());

        } catch (Exception e) {
            log.error("Failed to extract image URLs from article {}: {}", 
                    article.getId(), e.getMessage(), e);
        }

        return imageUrls;
    }

    /**
     * Normalize image URL to absolute form.
     * 
     * Examples:
     * - "//habr.com/..." → "https://habr.com/..."
     * - "/images/..." → "https://habr.com/images/..."
     * 
     * Reference: habr_parser.py lines 158-162
     */
    private String normalizeImageUrl(String url) {
        if (url == null || url.isEmpty()) {
            return url;
        }

        if (url.startsWith("//")) {
            return "https:" + url;
        } else if (url.startsWith("/")) {
            return "https://habr.com" + url;
        }

        return url;
    }

    /**
     * Extract article ID from URL.
     * 
     * Example: "https://habr.com/ru/articles/123456/" → "123456"
     */
    private String extractArticleId(String url) {
        // Try to extract from path: /articles/{id}/
        String[] parts = url.split("/");
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].equals("articles") && i + 1 < parts.length) {
                return parts[i + 1];
            }
        }

        log.warn("Could not extract article ID from URL: {}", url);
        return "unknown";
    }

    /**
     * Custom exception for HTML parsing errors
     */
    public static class HabrParseException extends Exception {
        public HabrParseException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
