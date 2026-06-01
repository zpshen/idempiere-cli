package com.idempiere.cli.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * CLI configuration - persisted as JSON file.
 * Stores server URL, auth tokens, and default login parameters.
 */
public class CliConfig {

    public static final String DEFAULT_SERVER_URL = "http://localhost:8080";
    private static final String CONFIG_DIR = ".idempiere-cli";
    private static final String CONFIG_FILE = "config.json";

    private String serverUrl = DEFAULT_SERVER_URL;
    private AuthConfig auth = new AuthConfig();

    public String getServerUrl() { return serverUrl; }
    public void setServerUrl(String serverUrl) { this.serverUrl = serverUrl; }

    public AuthConfig getAuth() { return auth; }
    public void setAuth(AuthConfig auth) { this.auth = auth; }

    public static class AuthConfig {
        private String token;
        private String refreshToken;
        private String userName;
        private Integer clientId;
        private Integer roleId;
        private Integer orgId;
        private Integer warehouseId;
        private Long expiresAt;

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public String getRefreshToken() { return refreshToken; }
        public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }
        public String getUserName() { return userName; }
        public void setUserName(String userName) { this.userName = userName; }
        public Integer getClientId() { return clientId; }
        public void setClientId(Integer clientId) { this.clientId = clientId; }
        public Integer getRoleId() { return roleId; }
        public void setRoleId(Integer roleId) { this.roleId = roleId; }
        public Integer getOrgId() { return orgId; }
        public void setOrgId(Integer orgId) { this.orgId = orgId; }
        public Integer getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Integer warehouseId) { this.warehouseId = warehouseId; }
        public Long getExpiresAt() { return expiresAt; }
        public void setExpiresAt(Long expiresAt) { this.expiresAt = expiresAt; }

        @JsonIgnore
        public boolean isTokenExpired() {
            if (expiresAt == null) return true;
            return System.currentTimeMillis() / 1000 > expiresAt - 60; // 1 min buffer
        }

        @JsonIgnore
        public boolean isLoggedIn() {
            return token != null && !token.isEmpty();
        }
    }

    public static String getDefaultConfigPath() {
        String home = System.getProperty("user.home");
        return Paths.get(home, CONFIG_DIR, CONFIG_FILE).toString();
    }

    public static CliConfig load(String configPath) {
        if (configPath == null) {
            configPath = getDefaultConfigPath();
        }
        File file = new File(configPath);
        if (!file.exists()) {
            CliConfig config = new CliConfig();
            save(config, configPath);
            return config;
        }
        try {
            ObjectMapper mapper = new ObjectMapper();
            return mapper.readValue(file, CliConfig.class);
        } catch (IOException e) {
            System.err.println("Warning: Cannot read config file, using defaults. " + e.getMessage());
            return new CliConfig();
        }
    }

    public static void save(CliConfig config, String configPath) {
        try {
            Path path = Paths.get(configPath);
            Files.createDirectories(path.getParent());
            ObjectMapper mapper = new ObjectMapper();
            mapper.writerWithDefaultPrettyPrinter().writeValue(path.toFile(), config);
        } catch (IOException e) {
            System.err.println("Warning: Cannot save config file. " + e.getMessage());
        }
    }
}
