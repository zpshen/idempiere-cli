package com.idempiere.cli.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response from PUT /api/v1/auth/tokens or POST with parameters set.
 * Contains the complete token with all claims.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class FullLoginResponse {

    @JsonProperty("userId")
    private int userId;

    @JsonProperty("clientId")
    private int clientId;

    @JsonProperty("roleId")
    private int roleId;

    @JsonProperty("organizationId")
    private int organizationId;

    @JsonProperty("warehouseId")
    private int warehouseId;

    @JsonProperty("language")
    private String language;

    @JsonProperty("menuTreeId")
    private int menuTreeId;

    @JsonProperty("token")
    private String token;

    @JsonProperty("refresh_token")
    private String refreshToken;

    // Getters & Setters
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public int getClientId() { return clientId; }
    public void setClientId(int clientId) { this.clientId = clientId; }
    public int getRoleId() { return roleId; }
    public void setRoleId(int roleId) { this.roleId = roleId; }
    public int getOrganizationId() { return organizationId; }
    public void setOrganizationId(int organizationId) { this.organizationId = organizationId; }
    public int getWarehouseId() { return warehouseId; }
    public void setWarehouseId(int warehouseId) { this.warehouseId = warehouseId; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public int getMenuTreeId() { return menuTreeId; }
    public void setMenuTreeId(int menuTreeId) { this.menuTreeId = menuTreeId; }
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }
}
