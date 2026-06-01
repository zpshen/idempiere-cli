package com.idempiere.cli.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response from GET /api/v1/auth/roles
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class RoleListResponse {
    @JsonProperty("roles")
    private RoleItem[] roles;

    public RoleItem[] getRoles() { return roles; }
    public void setRoles(RoleItem[] roles) { this.roles = roles; }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RoleItem {
        private int id;
        private String name;
        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }
}
