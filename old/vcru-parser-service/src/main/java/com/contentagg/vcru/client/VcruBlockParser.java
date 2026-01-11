package com.contentagg.vcru.client;

import com.contentagg.vcru.client.dto.VcruArticle;
import com.contentagg.vcru.client.dto.VcruBlock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Parser for VC.ru block-based content.
 *
 * VC.ru uses a block-based content model where articles consist of typed blocks:
 * - text: Plain text content
 * - header: Heading with level (1-6)
 * - quote: Blockquote
 * - media: Image gallery (multiple images)
 * - image: Single embedded image
 * - list: Ordered/unordered list
 *
 * Images are stored on Leonardo CDN:
 * - Format: https://leonardo.osnova.io/{uuid}/
 * - UUID is extracted from block data
 *
 * Reference: .claude/context/examples/vcru/vc_parser.py lines 132-172, 278-322
 */
@Component
public class VcruBlockParser {

    private static final Logger log = LoggerFactory.getLogger(VcruBlockParser.class);
    private static final String LEONARDO_CDN_BASE = "https://leonardo.osnova.io/";

    /**
     * Extract image URLs from article blocks.
     *
     * Looks for:
     * - media blocks: data.items[].image.data.uuid
     * - image blocks: data.items[].image.data.uuid or data.image.data.uuid
     *
     * @param article Article with blocks
     * @return List of image URLs
     */
    public List<String> extractImageUrls(VcruArticle article) {
        if (article == null || article.blocks() == null) {
            return List.of();
        }

        List<String> imageUrls = new ArrayList<>();

        for (VcruBlock block : article.blocks()) {
            try {
                switch (block.type()) {
                    case "media" -> extractMediaBlockImages(block, imageUrls);
                    case "image" -> extractImageBlockImages(block, imageUrls);
                }
            } catch (Exception e) {
                log.warn("Failed to extract images from block type '{}': {}",
                        block.type(), e.getMessage());
            }
        }

        log.debug("Extracted {} images from article {}", imageUrls.size(), article.id());
        return imageUrls;
    }

    /**
     * Extract images from media block.
     *
     * Structure: { "type": "media", "data": { "items": [{ "image": { "data": { "uuid": "..." } } }] } }
     */
    @SuppressWarnings("unchecked")
    private void extractMediaBlockImages(VcruBlock block, List<String> imageUrls) {
        Map<String, Object> data = block.data();
        if (data == null) return;

        Object itemsObj = data.get("items");
        if (!(itemsObj instanceof List)) return;

        List<Map<String, Object>> items = (List<Map<String, Object>>) itemsObj;

        for (Map<String, Object> item : items) {
            Object imageObj = item.get("image");
            if (!(imageObj instanceof Map)) continue;

            Map<String, Object> image = (Map<String, Object>) imageObj;
            Object imageDataObj = image.get("data");
            if (!(imageDataObj instanceof Map)) continue;

            Map<String, Object> imageData = (Map<String, Object>) imageDataObj;
            Object uuidObj = imageData.get("uuid");

            if (uuidObj instanceof String uuid) {
                String url = LEONARDO_CDN_BASE + uuid + "/";
                imageUrls.add(url);
                log.trace("Extracted image from media block: {}", url);
            }
        }
    }

    /**
     * Extract images from image block.
     *
     * Two possible structures:
     * 1. { "type": "image", "data": { "items": [{ "image": { "data": { "uuid": "..." } } }] } }
     * 2. { "type": "image", "data": { "image": { "data": { "uuid": "..." } } } }
     */
    @SuppressWarnings("unchecked")
    private void extractImageBlockImages(VcruBlock block, List<String> imageUrls) {
        Map<String, Object> data = block.data();
        if (data == null) return;

        // Try structure 1: items array
        Object itemsObj = data.get("items");
        if (itemsObj instanceof List) {
            List<Map<String, Object>> items = (List<Map<String, Object>>) itemsObj;
            for (Map<String, Object> item : items) {
                extractUuidFromImageData(item, imageUrls);
            }
        }

        // Try structure 2: direct image object
        extractUuidFromImageData(data, imageUrls);
    }

    /**
     * Extract UUID from image data structure.
     */
    @SuppressWarnings("unchecked")
    private void extractUuidFromImageData(Map<String, Object> item, List<String> imageUrls) {
        Object imageObj = item.get("image");
        if (!(imageObj instanceof Map)) return;

        Map<String, Object> image = (Map<String, Object>) imageObj;
        Object imageDataObj = image.get("data");
        if (!(imageDataObj instanceof Map)) return;

        Map<String, Object> imageData = (Map<String, Object>) imageDataObj;
        Object uuidObj = imageData.get("uuid");

        if (uuidObj instanceof String uuid) {
            String url = LEONARDO_CDN_BASE + uuid + "/";
            imageUrls.add(url);
            log.trace("Extracted image from image block: {}", url);
        }
    }

    /**
     * Convert blocks to plain text for content hash calculation.
     *
     * Extracts text from:
     * - text blocks
     * - header blocks
     * - quote blocks
     * - list blocks
     *
     * Skips media/image blocks.
     *
     * @param blocks Article blocks
     * @return Plain text content
     */
    public String blocksToPlainText(List<VcruBlock> blocks) {
        if (blocks == null || blocks.isEmpty()) {
            return "";
        }

        StringBuilder text = new StringBuilder();

        for (VcruBlock block : blocks) {
            try {
                String blockText = extractTextFromBlock(block);
                if (blockText != null && !blockText.isEmpty()) {
                    text.append(blockText).append("\n\n");
                }
            } catch (Exception e) {
                log.warn("Failed to extract text from block type '{}': {}",
                        block.type(), e.getMessage());
            }
        }

        return text.toString().trim();
    }

    /**
     * Extract text from a single block based on its type.
     */
    private String extractTextFromBlock(VcruBlock block) {
        if (block.data() == null) {
            return "";
        }

        return switch (block.type()) {
            case "text" -> extractTextField(block.data(), "text");
            case "header" -> {
                Object level = block.data().get("level");
                String text = extractTextField(block.data(), "text");
                yield "#".repeat(level instanceof Integer l ? l : 2) + " " + text;
            }
            case "quote" -> "> " + extractTextField(block.data(), "text");
            case "list" -> extractListText(block.data());
            default -> "";
        };
    }

    /**
     * Extract text field from block data.
     */
    private String extractTextField(Map<String, Object> data, String fieldName) {
        Object textObj = data.get(fieldName);
        return textObj instanceof String text ? text : "";
    }

    /**
     * Extract text from list block.
     *
     * Structure: { "type": "list", "data": { "style": "ordered|unordered", "items": ["text1", "text2"] } }
     */
    @SuppressWarnings("unchecked")
    private String extractListText(Map<String, Object> data) {
        Object itemsObj = data.get("items");
        if (!(itemsObj instanceof List)) {
            return "";
        }

        List<String> items = (List<String>) itemsObj;
        StringBuilder listText = new StringBuilder();

        Object styleObj = data.get("style");
        boolean ordered = "ordered".equals(styleObj);

        for (int i = 0; i < items.size(); i++) {
            String prefix = ordered ? (i + 1) + ". " : "- ";
            listText.append(prefix).append(items.get(i)).append("\n");
        }

        return listText.toString();
    }

    /**
     * Custom exception for block parsing errors.
     */
    public static class BlockParseException extends RuntimeException {
        public BlockParseException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
