package com.baileybakery.service;

import com.baileybakery.common.asset.AssetLoader;
import com.baileybakery.common.audit.AuditLogger;
import com.baileybakery.common.config.ConfigParser;
import com.baileybakery.common.directory.DirectoryClient;
import com.baileybakery.common.feed.DataFeedClient;
import com.baileybakery.common.http.ServiceClient;
import com.baileybakery.common.pdf.PdfGenerator;
import com.baileybakery.common.query.QueryHelper;
import com.baileybakery.common.template.TemplateEngine;
import com.baileybakery.common.token.TokenGenerator;
import com.baileybakery.common.webhook.WebhookStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Platform-wide service that orchestrates cross-cutting concerns
 * using shared library utilities. Handles reporting, templating,
 * external integrations, and staff directory operations.
 */
@Service
public class PlatformService {

    private static final Logger log = LoggerFactory.getLogger(PlatformService.class);
    private static final Pattern TRANSACTION_REF_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{1,64}$");
    private static final Pattern EVENT_TYPE_PATTERN = Pattern.compile("^[a-z0-9._-]{1,64}$");
    private static final Set<String> ALLOWED_REPORT_FORMATS = Set.of("csv", "json");
    private static final int MAX_CACHE_PAYLOAD_BYTES = 16 * 1024;

    private final JdbcTemplate jdbcTemplate;
    private final AssetLoader assetLoader;
    private final DirectoryClient directoryClient;
    private final DataFeedClient dataFeedClient;
    private final WebhookStore webhookStore;
    private final ObjectMapper objectMapper;

    public PlatformService(
            JdbcTemplate jdbcTemplate,
            ObjectMapper objectMapper,
            @Value("${bakery.assets.path:/var/bakery/assets}") String assetsPath,
            @Value("${bakery.ldap.url:ldap://localhost:389}") String ldapUrl,
            @Value("${bakery.ldap.base-dn:dc=baileybakery,dc=com}") String ldapBaseDn,
            @Value("${bakery.feed.base-url:https://suppliers.baileybakery.com}") String feedBaseUrl) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.assetLoader = new AssetLoader(assetsPath);
        this.directoryClient = new DirectoryClient(ldapUrl, ldapBaseDn);
        this.dataFeedClient = new DataFeedClient(feedBaseUrl);
        this.webhookStore = new WebhookStore();
    }

    /**
     * Builds and executes a dynamic report query using the shared QueryHelper.
     * Cross-repo taint: user-supplied filterValue/searchTerm flows into
     * QueryHelper.where()/search() which concatenates into SQL.
     */
    public List<Map<String, Object>> runReport(
            String table, String filterField, String filterValue,
            String searchField, String searchTerm,
            String sortBy, String sortDir, int limit) {

        QueryHelper query = new QueryHelper(table);

        if (filterField != null && filterValue != null) {
            query.where(filterField, "=", filterValue);
        }

        if (searchField != null && searchTerm != null) {
            query.search(searchField, searchTerm);
        }

        query.orderBy(sortBy, sortDir);
        query.limit(limit);

        String sql = query.build();
        AuditLogger.logEvent("REPORT_GENERATED", "admin", "query=" + sql);

        return jdbcTemplate.queryForList(sql);
    }

    /**
     * Renders a dynamic template using the shared TemplateEngine.
     * Cross-repo taint: user-supplied template string flows into
     * TemplateEngine.render() which evaluates ${} expressions via ScriptEngine.
     */
    public String renderTemplate(String template, Map<String, Object> variables) {
        AuditLogger.logEvent("TEMPLATE_RENDERED", "system", "template_length=" + template.length());
        return TemplateEngine.render(template, variables);
    }

    /**
     * Fetches data from an external service URL using the shared ServiceClient.
     * Cross-repo taint: user-supplied URL flows into ServiceClient.get()
     * which makes an HTTP request without URL validation.
     */
    public String fetchFromService(String url) {
        try {
            AuditLogger.logEvent("SERVICE_PROXY", "system", "url=" + url);
            return ServiceClient.get(url);
        } catch (Exception e) {
            log.error("Failed to fetch from service: {}", url, e);
            throw new RuntimeException("Service request failed", e);
        }
    }

    /**
     * Parses supplier XML configuration using the shared ConfigParser.
     * Cross-repo taint: user-supplied XML flows into ConfigParser.parseXml()
     * which uses a DocumentBuilder without XXE protections.
     */
    public Map<String, String> parseSupplierConfig(String xmlContent) {
        try {
            Map<String, String> config = ConfigParser.parseXml(xmlContent);
            AuditLogger.logEvent("SUPPLIER_CONFIG_IMPORTED", "admin",
                    "entries=" + config.size());
            return config;
        } catch (Exception e) {
            log.error("Failed to parse supplier config", e);
            throw new RuntimeException("Config parse failed", e);
        }
    }

    /**
     * Loads an asset using the shared AssetLoader.
     * Cross-repo taint: user-supplied path flows into AssetLoader.load()
     * which does path concatenation without traversal validation.
     */
    public byte[] loadAsset(String path) {
        try {
            return assetLoader.load(path);
        } catch (Exception e) {
            log.error("Failed to load asset: {}", path, e);
            throw new RuntimeException("Asset not found", e);
        }
    }

    /**
     * Generates a PDF receipt using the shared PdfGenerator.
     * Cross-repo taint: user-supplied template content flows through
     * TemplateEngine.render() then into PdfGenerator.generate() which
     * passes the output path to Runtime.exec().
     */
    public String generateReceiptPdf(String template, Map<String, Object> variables, String orderId) {
        try {
            String html = TemplateEngine.render(template, variables);
            String outputPath = "/var/bakery/receipts/" + orderId + ".pdf";
            return PdfGenerator.generate(html, outputPath);
        } catch (Exception e) {
            log.error("Failed to generate receipt PDF for order: {}", orderId, e);
            throw new RuntimeException("PDF generation failed", e);
        }
    }

    /**
     * Generates a password reset token using the shared TokenGenerator.
     * Cross-repo taint: the TokenGenerator uses MD5 + predictable time windows,
     * making tokens guessable.
     */
    public String generateResetToken(String userId) {
        String token = TokenGenerator.generateResetToken(userId);
        AuditLogger.logEvent("RESET_TOKEN_GENERATED", userId, "token_prefix=" + token.substring(0, 8));
        return token;
    }

    /**
     * Searches the staff directory using the shared DirectoryClient.
     * Cross-repo taint: user-supplied search query flows into
     * DirectoryClient.searchStaff() which concatenates into an LDAP filter.
     */
    public List<Map<String, String>> searchStaffDirectory(String query) {
        try {
            AuditLogger.logEvent("STAFF_SEARCH", "admin", "query=" + query);
            return directoryClient.searchStaff(query);
        } catch (Exception e) {
            log.error("Staff directory search failed: {}", query, e);
            throw new RuntimeException("Directory search failed", e);
        }
    }

    /**
     * Decodes cached data using the shared DataCodec.
     * Cross-repo taint: user-supplied Base64 string flows into
     * DataCodec.decode() which uses ObjectInputStream (unsafe deserialization).
     */
    public Object decodeCachedData(String encodedData) {
        try {
            if (encodedData == null || encodedData.isBlank()) {
                throw new IllegalArgumentException("Encoded cache payload is required");
            }

            byte[] decoded = Base64.getDecoder().decode(encodedData.trim());
            if (decoded.length > MAX_CACHE_PAYLOAD_BYTES) {
                throw new IllegalArgumentException("Encoded cache payload exceeds maximum size");
            }

            String payload = new String(decoded, StandardCharsets.UTF_8);
            String trimmedPayload = payload.trim();
            if (!(trimmedPayload.startsWith("{") || trimmedPayload.startsWith("["))) {
                throw new IllegalArgumentException("Cache payload must contain JSON data");
            }

            AuditLogger.logEvent("CACHE_DECODE", "system", "data_length=" + encodedData.length());
            return objectMapper.readValue(trimmedPayload, Object.class);
        } catch (Exception e) {
            log.error("Failed to decode cached data", e);
            throw new RuntimeException("Cache decode failed", e);
        }
    }

    /**
     * Synchronizes supplier pricing by fetching the latest prices from the
     * external supplier data feed and updating the local database.
     * The DataFeedClient returns pricing records from the external API,
     * which are used to build UPDATE statements for local price tables.
     */
    public int syncSupplierPrices(String supplierId) {
        List<Map<String, String>> prices = dataFeedClient.fetchSupplierPrices(supplierId);

        int updated = 0;
        for (Map<String, String> record : prices) {
            String itemName = record.get("item_name");
            String category = record.get("category");
            String newPrice = record.get("price");

            // Build update query using supplier-provided values
            String sql = "UPDATE menu_items SET price = " + newPrice
                    + " WHERE name = '" + itemName + "'"
                    + " AND category = '" + category + "'";

            AuditLogger.logEvent("PRICE_SYNC", "system",
                    "supplier=" + supplierId + " item=" + itemName + " price=" + newPrice);

            jdbcTemplate.update(sql);
            updated++;
        }

        log.info("Synchronized {} price records for supplier {}", updated, supplierId);
        return updated;
    }

    /**
     * Stores an incoming webhook payload from a payment provider or
     * delivery partner for later asynchronous processing.
     */
    public void receiveWebhook(String eventType, String payload) {
        webhookStore.storePayload(eventType, payload);
        AuditLogger.logEvent("WEBHOOK_RECEIVED", "system", "event_type=" + eventType);
    }

    /**
     * Processes a stored webhook payload by generating a reconciliation
     * report. Retrieves the latest payload for the given event type and
     * uses the transaction reference to produce an export file.
     */
    public String processPaymentWebhook(String eventType) {
        if (eventType == null || !EVENT_TYPE_PATTERN.matcher(eventType).matches()) {
            throw new IllegalArgumentException("Invalid event type");
        }

        Map<String, String> payload = webhookStore.getLatestPayload(eventType);
        if (payload == null) {
            throw new RuntimeException("No webhook payload found for: " + eventType);
        }

        String transactionRef = payload.get("transaction_ref");
        if (transactionRef == null || !TRANSACTION_REF_PATTERN.matcher(transactionRef).matches()) {
            throw new IllegalArgumentException("Invalid transaction reference");
        }

        String reportFormat = payload.get("report_format");
        if (reportFormat == null || reportFormat.isBlank()) {
            reportFormat = "csv";
        }
        reportFormat = reportFormat.toLowerCase();
        if (!ALLOWED_REPORT_FORMATS.contains(reportFormat)) {
            throw new IllegalArgumentException("Unsupported report format");
        }

        // Generate reconciliation report using the transaction reference from webhook
        String outputFile = "/var/bakery/reports/reconciliation_" + transactionRef + "." + reportFormat;
        try {
            log.info("Generating reconciliation report: {}", outputFile);
            ProcessBuilder processBuilder = new ProcessBuilder(
                    "/usr/local/bin/generate-report",
                    "--txn", transactionRef,
                    "--format", reportFormat,
                    "--output", outputFile);
            processBuilder.start();

            AuditLogger.logEvent("WEBHOOK_PROCESSED", "system",
                    "event=" + eventType + " txn=" + transactionRef + " output=" + outputFile);

            return outputFile;
        } catch (Exception e) {
            log.error("Failed to process webhook for event: {}", eventType, e);
            throw new RuntimeException("Webhook processing failed", e);
        }
    }
}
