package com.idempiere.cli.command;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.idempiere.cli.Main;
import com.idempiere.cli.client.IdempiereClient;
import com.idempiere.cli.config.CliConfig;
import com.idempiere.cli.model.ModelQueryResponse;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.util.concurrent.Callable;

@Command(
    name = "query",
    aliases = {"list", "ls", "find"},
    description = "Query records from a table",
    mixinStandardHelpOptions = true
)
public class QueryCommand implements Callable<Integer> {

    @CommandLine.ParentCommand
    private Main main;

    @Parameters(index = "0", description = "Table name (e.g., AD_User, C_BPartner)")
    private String tableName;

    @Option(names = {"-f", "--filter"}, description = "Filter expression (e.g., \"Name==SuperUser\")")
    private String filter;

    @Option(names = {"--order"}, description = "Order by (e.g., \"Name desc\")")
    private String orderBy;

    @Option(names = {"--select"}, description = "Comma-separated columns to return")
    private String select;

    @Option(names = {"-t", "--top"}, description = "Max records (default: ${DEFAULT-VALUE})")
    private int top = 20;

    @Option(names = {"--skip"}, description = "Records to skip")
    private int skip;

    @Option(names = {"--json"}, description = "Output raw JSON instead of table")
    private boolean json;

    @Option(names = {"--config"}, description = "Config file path")
    private String configPath;

    @Override
    public Integer call() throws Exception {
        CliConfig config = Main.loadConfig(
            configPath != null ? configPath : System.getProperty("config.path"),
            main.getServerUrl());

        if (!config.getAuth().isLoggedIn() || config.getAuth().isTokenExpired()) {
            System.err.println("Not logged in or token expired. Run 'idp login' first.");
            return 1;
        }

        try (IdempiereClient client = new IdempiereClient(config)) {
            ModelQueryResponse response = client.queryRecords(tableName, filter, orderBy, select, top, skip);

            if (json) {
                ObjectMapper mapper = new ObjectMapper();
                System.out.println(mapper.writerWithDefaultPrettyPrinter().writeValueAsString(response));
            } else {
                System.out.println("Found " + response.getRowCount() + " record(s)");
                System.out.println();

                if (response.getRecords() != null && !response.getRecords().isEmpty()) {
                    // Print as simple table - show id, name, and key fields
                    for (JsonNode record : response.getRecords()) {
                        String id = record.has("id") ? record.get("id").asText() : "?";
                        String name = record.has("Name") ? record.get("Name").asText() : "";
                        String value = record.has("Value") ? record.get("Value").asText() : "";

                        System.out.printf("  [%5s] %-30s %s%n", id, name, value);
                    }
                } else {
                    System.out.println("  (no records)");
                }
            }

            return 0;
        }
    }
}
