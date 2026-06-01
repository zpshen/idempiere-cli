package com.idempiere.cli.command;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.idempiere.cli.Main;
import com.idempiere.cli.client.IdempiereClient;
import com.idempiere.cli.config.CliConfig;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

import java.util.Iterator;
import java.util.concurrent.Callable;

@Command(
    name = "get",
    description = "Get a single record by ID",
    mixinStandardHelpOptions = true
)
public class GetCommand implements Callable<Integer> {

    @CommandLine.ParentCommand
    private Main main;

    @Parameters(index = "0", description = "Table name (e.g., AD_User)")
    private String tableName;

    @Parameters(index = "1", description = "Record ID or UUID")
    private String id;

    @CommandLine.Option(names = {"--raw"}, description = "Output raw JSON")
    private boolean raw;

    @CommandLine.Option(names = {"--config"}, description = "Config file path")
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
            JsonNode record = client.getRecord(tableName, id);

            if (raw) {
                ObjectMapper mapper = new ObjectMapper();
                System.out.println(mapper.writerWithDefaultPrettyPrinter().writeValueAsString(record));
            } else {
                System.out.println("Record: " + tableName + " [" + id + "]");
                System.out.println();
                printFields(record, "");
            }

            return 0;
        }
    }

    private void printFields(JsonNode node, String indent) {
        if (node == null) return;

        if (node.isObject()) {
            Iterator<String> fields = node.fieldNames();
            while (fields.hasNext()) {
                String field = fields.next();
                JsonNode value = node.get(field);

                if (value.isObject() && value.has("identifier") && value.has("id")) {
                    // Association reference
                    String identifier = value.get("identifier").asText("?");
                    String refId = value.get("id").asText("?");
                    System.out.printf("%s%-25s : %s (id: %s)%n", indent, field, identifier, refId);
                } else if (value.isObject() || value.isArray()) {
                    System.out.printf("%s%-25s :%n", indent, field);
                    printFields(value, indent + "  ");
                } else {
                    System.out.printf("%s%-25s : %s%n", indent, field, formatValue(value));
                }
            }
        } else if (node.isArray()) {
            for (int i = 0; i < node.size(); i++) {
                System.out.printf("%s[%d] ", indent, i);
                printFields(node.get(i), indent + "  ");
            }
        }
    }

    private String formatValue(JsonNode value) {
        if (value == null || value.isNull()) return "-";
        if (value.isBoolean()) return value.asBoolean() ? "Y" : "N";
        if (value.isTextual()) return value.asText();
        return value.toString();
    }
}
