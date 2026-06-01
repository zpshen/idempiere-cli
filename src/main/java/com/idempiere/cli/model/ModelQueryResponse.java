package com.idempiere.cli.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

/**
 * Response from GET /api/v1/models/{tableName}
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ModelQueryResponse {

    @JsonProperty("page-count")
    private int pageCount;

    @JsonProperty("records-size")
    private int recordsSize;

    @JsonProperty("skip-records")
    private int skipRecords;

    @JsonProperty("row-count")
    private int rowCount;

    @JsonProperty("records")
    private List<JsonNode> records;

    @JsonProperty("array-count")
    private int arrayCount;

    public int getPageCount() { return pageCount; }
    public void setPageCount(int pageCount) { this.pageCount = pageCount; }
    public int getRecordsSize() { return recordsSize; }
    public void setRecordsSize(int recordsSize) { this.recordsSize = recordsSize; }
    public int getSkipRecords() { return skipRecords; }
    public void setSkipRecords(int skipRecords) { this.skipRecords = skipRecords; }
    public int getRowCount() { return rowCount; }
    public void setRowCount(int rowCount) { this.rowCount = rowCount; }
    public List<JsonNode> getRecords() { return records; }
    public void setRecords(List<JsonNode> records) { this.records = records; }
    public int getArrayCount() { return arrayCount; }
    public void setArrayCount(int arrayCount) { this.arrayCount = arrayCount; }
}
