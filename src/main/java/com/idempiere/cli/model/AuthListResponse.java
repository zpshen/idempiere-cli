package com.idempiere.cli.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Response from auth list endpoints (organizations, warehouses)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AuthListResponse {

    @JsonProperty("organizations")
    private List<NamedItem> organizations;

    @JsonProperty("warehouses")
    private List<NamedItem> warehouses;

    public List<NamedItem> getOrganizations() { return organizations; }
    public void setOrganizations(List<NamedItem> organizations) { this.organizations = organizations; }
    public List<NamedItem> getWarehouses() { return warehouses; }
    public void setWarehouses(List<NamedItem> warehouses) { this.warehouses = warehouses; }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class NamedItem {
        private int id;
        private String name;
        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }
}
