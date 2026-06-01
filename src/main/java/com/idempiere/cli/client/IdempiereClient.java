package com.idempiere.cli.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.idempiere.cli.config.CliConfig;
import com.idempiere.cli.model.*;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Low-level REST client for iDempiere API.
 * Handles HTTP requests, JSON serialization, and auth header injection.
 */
public class IdempiereClient implements AutoCloseable {

    private final HttpClient httpClient;
    private final ObjectMapper mapper;
    private final String baseUrl;
    private CliConfig config;

    public IdempiereClient(CliConfig config) {
        this.config = config;
        this.baseUrl = config.getServerUrl().replaceAll("/+$", "");
        this.mapper = new ObjectMapper();
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    }

    // ============================================================
    // Auth Endpoints
    // ============================================================

    /**
     * Step 1: Initial login - returns token + list of available clients.
     */
    public LoginResponse login(String userName, String password) throws Exception {
        ObjectNode body = mapper.createObjectNode()
            .put("userName", userName)
            .put("password", password);

        String response = post("/api/v1/auth/tokens", body.toString());
        return mapper.readValue(response, LoginResponse.class);
    }

    /**
     * Step 2a: Get roles for a client.
     */
    public RoleListResponse getRoles(int clientId) throws Exception {
        String response = get("/api/v1/auth/roles?client=" + clientId);
        return mapper.readValue(response, RoleListResponse.class);
    }

    /**
     * Step 2b: Get organizations for a client and role.
     */
    public AuthListResponse getOrganizations(int clientId, int roleId) throws Exception {
        String response = get(
            String.format("/api/v1/auth/organizations?client=%d&role=%d", clientId, roleId)
        );
        return mapper.readValue(response, AuthListResponse.class);
    }

    /**
     * Step 2c: Get warehouses for a client, role, and org.
     */
    public AuthListResponse getWarehouses(int clientId, int roleId, int orgId) throws Exception {
        String response = get(
            String.format("/api/v1/auth/warehouses?client=%d&role=%d&organization=%d", clientId, roleId, orgId)
        );
        return mapper.readValue(response, AuthListResponse.class);
    }

    /**
     * Step 3: Complete login - set full login parameters and get a complete token.
     */
    public FullLoginResponse setLoginParameters(int clientId, int roleId, int orgId, int warehouseId) throws Exception {
        ObjectNode body = mapper.createObjectNode()
            .put("clientId", String.valueOf(clientId))
            .put("roleId", String.valueOf(roleId))
            .put("organizationId", String.valueOf(orgId))
            .put("warehouseId", String.valueOf(warehouseId));

        String response = put("/api/v1/auth/tokens", body.toString());
        return mapper.readValue(response, FullLoginResponse.class);
    }

    /**
     * One-step full login: login + set parameters in a single POST request.
     */
    public FullLoginResponse fullLogin(String userName, String password,
                                        int clientId, int roleId,
                                        int orgId, int warehouseId) throws Exception {
        ObjectNode params = mapper.createObjectNode()
            .put("clientId", String.valueOf(clientId))
            .put("roleId", String.valueOf(roleId))
            .put("organizationId", String.valueOf(orgId))
            .put("warehouseId", String.valueOf(warehouseId));

        ObjectNode body = mapper.createObjectNode()
            .put("userName", userName)
            .put("password", password)
            .set("parameters", params);

        String response = post("/api/v1/auth/tokens", body.toString());
        return mapper.readValue(response, FullLoginResponse.class);
    }

    // ============================================================
    // Data Endpoints
    // ============================================================

    /**
     * List available model tables (GET /api/v1/models).
     */
    public ModelListResponse listModels(String filter) throws Exception {
        String path = "/api/v1/models";
        if (filter != null && !filter.isEmpty()) {
            path += "?filter=" + urlEncode(filter);
        }
        String response = get(path);
        return mapper.readValue(response, ModelListResponse.class);
    }

    /**
     * Query records from a table.
     */
    public ModelQueryResponse queryRecords(String tableName, String filter,
                                            String orderBy, String select,
                                            int top, int skip) throws Exception {
        StringBuilder path = new StringBuilder("/api/v1/models/");
        path.append(tableName);

        String sep = "?";
        if (filter != null && !filter.isEmpty()) {
            path.append(sep).append("filter=").append(urlEncode(filter));
            sep = "&";
        }
        if (orderBy != null && !orderBy.isEmpty()) {
            path.append(sep).append("order=").append(urlEncode(orderBy));
            sep = "&";
        }
        if (select != null && !select.isEmpty()) {
            path.append(sep).append("select=").append(urlEncode(select));
            sep = "&";
        }
        if (top > 0) {
            path.append(sep).append("top=").append(top);
            sep = "&";
        }
        if (skip > 0) {
            path.append(sep).append("skip=").append(skip);
            sep = "&";
        }

        String response = get(path.toString());
        return mapper.readValue(response, ModelQueryResponse.class);
    }

    /**
     * Get a single record by ID.
     */
    public JsonNode getRecord(String tableName, String id) throws Exception {
        String response = get("/api/v1/models/" + tableName + "/" + id);
        return mapper.readTree(response);
    }

    /**
     * Create a new record.
     */
    public JsonNode createRecord(String tableName, String jsonBody) throws Exception {
        String response = post("/api/v1/models/" + tableName, jsonBody);
        return mapper.readTree(response);
    }

    /**
     * Update an existing record.
     */
    public JsonNode updateRecord(String tableName, String id, String jsonBody) throws Exception {
        String response = put("/api/v1/models/" + tableName + "/" + id, jsonBody);
        return mapper.readTree(response);
    }

    /**
     * Delete a record.
     */
    public JsonNode deleteRecord(String tableName, String id) throws Exception {
        String response = delete("/api/v1/models/" + tableName + "/" + id);
        return mapper.readTree(response);
    }

    // ============================================================
    // Health Check
    // ============================================================

    public boolean healthCheck() throws Exception {
        try {
            String response = get("/api/v1/health");
            JsonNode node = mapper.readTree(response);
            return "UP".equals(node.get("status").asText());
        } catch (Exception e) {
            return false;
        }
    }

    // ============================================================
    // Process Endpoints
    // ============================================================

    /**
     * List available processes.
     */
    public JsonNode listProcesses(String filter) throws Exception {
        String path = "/api/v1/processes";
        if (filter != null && !filter.isEmpty()) {
            path += "?filter=" + urlEncode(filter);
        }
        return mapper.readTree(get(path));
    }

    /**
     * Get process details by slug.
     */
    public JsonNode getProcess(String slug) throws Exception {
        return mapper.readTree(get("/api/v1/processes/" + slug));
    }

    /**
     * Run a process.
     */
    public JsonNode runProcess(String slug, String jsonBody) throws Exception {
        return mapper.readTree(post("/api/v1/processes/" + slug, jsonBody));
    }

    // ============================================================
    // Job Endpoints
    // ============================================================

    /**
     * List active background jobs.
     */
    public JsonNode listJobs() throws Exception {
        return mapper.readTree(get("/api/v1/processes/jobs"));
    }

    /**
     * Get job details by AD_PInstance_ID.
     */
    public JsonNode getJob(int id) throws Exception {
        return mapper.readTree(get("/api/v1/processes/jobs/" + id));
    }

    /**
     * Run process as background job.
     */
    public JsonNode runJob(String slug, String jsonBody) throws Exception {
        return mapper.readTree(post("/api/v1/processes/jobs/" + slug, jsonBody));
    }

    // ============================================================
    // Window Endpoints
    // ============================================================

    /**
     * List available windows.
     */
    public JsonNode listWindows(String filter, String details, String select) throws Exception {
        StringBuilder path = new StringBuilder("/api/v1/windows");
        String sep = "?";
        if (filter != null && !filter.isEmpty()) {
            path.append(sep).append("filter=").append(urlEncode(filter));
            sep = "&";
        }
        if (details != null && !details.isEmpty()) {
            path.append(sep).append("expand=").append(urlEncode(details));
            sep = "&";
        }
        if (select != null && !select.isEmpty()) {
            path.append(sep).append("select=").append(urlEncode(select));
            sep = "&";
        }
        return mapper.readTree(get(path.toString()));
    }

    /**
     * Query window records (header tab).
     */
    public JsonNode queryWindowRecords(String slug, String filter, String sortColumn, int pageNo) throws Exception {
        StringBuilder path = new StringBuilder("/api/v1/windows/").append(slug);
        String sep = "?";
        if (filter != null && !filter.isEmpty()) {
            path.append(sep).append("filter=").append(urlEncode(filter));
            sep = "&";
        }
        if (sortColumn != null && !sortColumn.isEmpty()) {
            path.append(sep).append("$sort_column=").append(urlEncode(sortColumn));
            sep = "&";
        }
        if (pageNo > 0) {
            path.append(sep).append("$page_no=").append(pageNo);
            sep = "&";
        }
        return mapper.readTree(get(path.toString()));
    }

    /**
     * Get a single window record by ID.
     */
    public JsonNode getWindowRecord(String slug, int recordId, String details) throws Exception {
        StringBuilder path = new StringBuilder("/api/v1/windows/").append(slug).append("/").append(recordId);
        if (details != null && !details.isEmpty()) {
            path.append("?expand=").append(urlEncode(details));
        }
        return mapper.readTree(get(path.toString()));
    }

    /**
     * Get tabs for a window.
     */
    public JsonNode getWindowTabs(String slug) throws Exception {
        return mapper.readTree(get("/api/v1/windows/" + slug + "/tabs"));
    }

    /**
     * Get fields for a tab.
     */
    public JsonNode getTabFields(String slug, String tabSlug, String filter) throws Exception {
        StringBuilder path = new StringBuilder("/api/v1/windows/").append(slug).append("/tabs/").append(tabSlug).append("/fields");
        if (filter != null && !filter.isEmpty()) {
            path.append("?filter=").append(urlEncode(filter));
        }
        return mapper.readTree(get(path.toString()));
    }

    // ============================================================
    // Workflow Endpoints
    // ============================================================

    /**
     * Get pending workflow nodes for current user.
     */
    public JsonNode getWorkflowNodes() throws Exception {
        return mapper.readTree(get("/api/v1/workflow"));
    }

    /**
     * Get workflow nodes for a specific user.
     */
    public JsonNode getWorkflowNodes(String userId) throws Exception {
        return mapper.readTree(get("/api/v1/workflow/" + userId));
    }

    /**
     * Approve a workflow node.
     */
    public JsonNode approveWorkflowNode(String nodeId, String message) throws Exception {
        ObjectNode body = mapper.createObjectNode();
        body.put("nodeId", nodeId);
        if (message != null && !message.isEmpty()) {
            body.put("msg", message);
        }
        return mapper.readTree(put("/api/v1/workflow/approve/" + nodeId, body.toString()));
    }

    /**
     * Reject a workflow node.
     */
    public JsonNode rejectWorkflowNode(String nodeId, String message) throws Exception {
        ObjectNode body = mapper.createObjectNode();
        body.put("nodeId", nodeId);
        if (message != null && !message.isEmpty()) {
            body.put("msg", message);
        }
        return mapper.readTree(put("/api/v1/workflow/reject/" + nodeId, body.toString()));
    }

    /**
     * Forward a workflow node to another user.
     */
    public JsonNode forwardWorkflowNode(String nodeId, int toUserId, String message) throws Exception {
        ObjectNode body = mapper.createObjectNode();
        body.put("nodeId", nodeId);
        body.put("userToID", toUserId);
        if (message != null && !message.isEmpty()) {
            body.put("msg", message);
        }
        return mapper.readTree(put("/api/v1/workflow/forward/" + nodeId, body.toString()));
    }

    // ============================================================
    // HTTP Methods
    // ============================================================

    private String get(String path) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + path))
            .timeout(Duration.ofSeconds(30))
            .header("Accept", "application/json")
            .GET();

        injectAuth(builder);
        return execute(builder.build());
    }

    private String post(String path, String jsonBody) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + path))
            .timeout(Duration.ofSeconds(30))
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8));

        injectAuth(builder);
        return execute(builder.build());
    }

    private String put(String path, String jsonBody) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + path))
            .timeout(Duration.ofSeconds(30))
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .PUT(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8));

        injectAuth(builder);
        return execute(builder.build());
    }

    private String delete(String path) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + path))
            .timeout(Duration.ofSeconds(30))
            .header("Accept", "application/json")
            .DELETE();

        injectAuth(builder);
        return execute(builder.build());
    }

    /**
     * Inject Authorization header if a token is available.
     */
    private void injectAuth(HttpRequest.Builder builder) {
        if (config.getAuth() != null && config.getAuth().getToken() != null) {
            builder.header("Authorization", "Bearer " + config.getAuth().getToken());
        }
    }

    /**
     * Execute HTTP request and handle response.
     */
    private String execute(HttpRequest request) throws Exception {
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() >= 200 && response.statusCode() < 300) {
            String body = response.body();
            if (body == null || body.isEmpty()) {
                throw new ApiException(response.statusCode(), "Empty response from server");
            }
            return body;
        }

        // Try to extract error message from response body
        String errorMsg = "HTTP " + response.statusCode();
        if (response.body() != null && !response.body().isEmpty()) {
            try {
                JsonNode err = mapper.readTree(response.body());
                if (err.has("message")) {
                    errorMsg = err.get("message").asText();
                }
            } catch (Exception ignored) {
                errorMsg = response.body().length() < 200
                    ? response.body()
                    : response.body().substring(0, 200) + "...";
            }
        }

        throw new ApiException(response.statusCode(), errorMsg);
    }

    private static String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    @Override
    public void close() {
        // HttpClient doesn't need explicit closing in JDK 16
    }

    /**
     * API exception with HTTP status code.
     */
    public static class ApiException extends Exception {
        private final int statusCode;

        public ApiException(int statusCode, String message) {
            super(message);
            this.statusCode = statusCode;
        }

        public int getStatusCode() { return statusCode; }
    }
}
