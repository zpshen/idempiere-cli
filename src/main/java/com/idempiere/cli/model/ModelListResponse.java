package com.idempiere.cli.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Response from GET /api/v1/models (list of available model tables)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ModelListResponse {

    @JsonProperty("models")
    private List<ModelItem> models;

    public List<ModelItem> getModels() { return models; }
    public void setModels(List<ModelItem> models) { this.models = models; }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ModelItem {
        private int id;
        private String uid;

        @JsonProperty("model-name")
        private String modelName;

        private String name;
        private String description;

        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        public String getUid() { return uid; }
        public void setUid(String uid) { this.uid = uid; }
        public String getModelName() { return modelName; }
        public void setModelName(String modelName) { this.modelName = modelName; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        @Override
        public String toString() {
            return String.format("%-30s (ID: %d) %s", modelName != null ? modelName : name, id,
                description != null ? "- " + description : "");
        }
    }
}
