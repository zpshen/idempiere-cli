package com.idempiere.cli.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response from POST /api/v1/auth/tokens (initial login)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class LoginResponse {

    @JsonProperty("clients")
    private ClientItem[] clients;
    private String token;

    public ClientItem[] getClients() { return clients; }
    public void setClients(ClientItem[] clients) { this.clients = clients; }
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ClientItem {
        private int id;
        private String name;
        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }
}
