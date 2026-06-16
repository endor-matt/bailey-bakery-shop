package com.baileybakery.service;

import com.baileybakery.common.asset.AssetLoader;
import com.baileybakery.common.audit.AuditLogger;
import com.baileybakery.common.codec.DataCodec;
import com.baileybakery.common.config.ConfigParser;
import com.baileybakery.common.directory.DirectoryClient;
import com.baileybakery.common.feed.DataFeedClient;
import com.baileybakery.common.http.ServiceClient;
import com.baileybakery.common.pdf.PdfGenerator;
import com.baileybakery.common.query.QueryHelper;
import com.baileybakery.common.template.TemplateEngine;
import com.baileybakery.common.token.TokenGenerator;
import com.baileybakery.common.webhook.WebhookStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Platform-wide service that orchestrates cross-cutting concerns
 * using shared library utilities. Handles reporting, templating,
 * external integrations, and staff directory operations.
 */
@Service
public class PlatformService {

    private static final Logger log = LoggerFactory.getLogger(PlatformService.class);

    private final JdbcTemplate jdbcTemplate;
    private final AssetLoader assetLoader;
    private final DirectoryClient directoryClient;
    private final DataFeedClient dataFeedClient;
    private final WebhookStore webhookStore;

    public PlatformService(
            JdbcTemplate jdbcTemplate,
            @Value("${bakery.assets.path:/var/bakery/assets}") String assetsPath,
            @Value("${bakery.ldap.url:ldap://localhost:389}") String ldapUrl,
            @Value("${bakery.ldap.base-dn:dc=baileybakery,dc=com}") String ldapBaseDn,
            @Value("${bakery.feed.base-url:https://suppliers.baileybakery.com}") String feedBaseUrl) {
        this.jdbcTemplate = jdbcTemplate;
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

    // CWE-918 fix: restrict outbound requests to an explicit partner-domain allowlist
    private static final Set<String> ALLOWED_PROXY_HOSTS = Set.of(
            "delivery.baileybakery.com",
            "nutrition.baileybakery.com",
            "payments.baileybakery.com"
    );

    /**
     * Fetches data from an external service URL using the shared ServiceClient.
     * Only URLs whose host matches the partner-domain allowlist are permitted;
     * all other targets are rejected to prevent SSRF (CWE-918).
     */
    public String fetchFromService(String url) {
        try {
            java.net.URI uri = new java.net.URI(url);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(scheme) || host == null
                    || !ALLOWED_PROXY_HOSTS.contains(host.toLowerCase())) {
                throw new IllegalArgumentException(
                        "Proxy target not permitted: only HTTPS requests to authorised partner hosts are allowed");
            }
            AuditLogger.logEvent("SERVICE_PROXY", "system", "url=" + url);
            return ServiceClient.get(url);
        } catch (java.net.URISyntaxException e) {
            throw new IllegalArgumentException("Malformed proxy URL", e);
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
            AuditLogger.logEvent("CACHE_DECODE", "system", "data_length=" + encodedData.length());
            return DataCodec.decode(encodedData);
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
    // CWE-78 fix: allowlisted formats and tokenised ProcessBuilder replace shell-string exec
    private static final Set<String> ALLOWED_REPORT_FORMATS =
            Set.of("csv", "json", "pdf", "xml");
    private static final java.util.regex.Pattern SAFE_TXN_REF =
            java.util.regex.Pattern.compile("^[A-Za-z0-9_\\-]{1,64}$");

    public String processPaymentWebhook(String eventType) {
        Map<String, String> payload = webhookStore.getLatestPayload(eventType);
        if (payload == null) {
            throw new RuntimeException("No webhook payload found for: " + eventType);
        }

        String transactionRef = payload.get("transaction_ref");
        String reportFormat = payload.get("report_format");
        if (reportFormat == null) {
            reportFormat = "csv";
        }

        // Validate transactionRef against an alphanumeric allowlist to prevent
        // shell metacharacter injection (CWE-78).
        if (transactionRef == null || !SAFE_TXN_REF.matcher(transactionRef).matches()) {
            throw new IllegalArgumentException("Invalid transaction_ref in webhook payload");
        }
        // Validate reportFormat against a fixed allowlist.
        if (!ALLOWED_REPORT_FORMATS.contains(reportFormat)) {
            throw new IllegalArgumentException("Unsupported report format: " + reportFormat);
        }

        // Generate reconciliation report using the transaction reference from webhook.
        // ProcessBuilder with a discrete argument array avoids shell interpretation of
        // metacharacters even if validation is later relaxed.
        String outputFile = "/var/bakery/reports/reconciliation_" + transactionRef + "." + reportFormat;
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "/usr/local/bin/generate-report",
                    "--txn", transactionRef,
                    "--format", reportFormat,
                    "--output", outputFile);
            pb.redirectErrorStream(true);

            log.info("Generating reconciliation report: {}", outputFile);
            pb.start();

            AuditLogger.logEvent("WEBHOOK_PROCESSED", "system",
                    "event=" + eventType + " txn=" + transactionRef + " output=" + outputFile);

            return outputFile;
        } catch (Exception e) {
            log.error("Failed to process webhook for event: {}", eventType, e);
            throw new RuntimeException("Webhook processing failed", e);
        }
    }
}
