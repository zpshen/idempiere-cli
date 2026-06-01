package com.idempiere.cli.command;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.idempiere.cli.Main;
import com.idempiere.cli.client.IdempiereClient;
import com.idempiere.cli.config.CliConfig;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.Callable;

@Command(
    name = "update",
    aliases = {"modify", "edit", "set"},
    description = "Update an existing record",
    mixinStandardHelpOptions = true
)
public class UpdateCommand implements Callable<Integer> {

    @CommandLine.ParentCommand
    private Main main;

    @Parameters(index = "0", description = "Table name (e.g., C_BPartner)")
    private String tableName;

    @Parameters(index = "1", description = "Record ID or UUID")
    private String id;

    @Option(names = {"-d", "--data"}, description = "JSON data (inline) with fields to update")
    private String data;

    @Option(names = {"-f", "--file"}, description = "JSON data from file")
    private String dataFile;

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

        String jsonData;
        if (data != null) {
            jsonData = data;
        } else if (dataFile != null) {
            Path path = Paths.get(dataFile);
            jsonData = Files.readString(path);
        } else {
            System.err.println("Either --data or --file is required");
            return 1;
        }

        // Validate JSON
        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.readTree(jsonData);
        } catch (Exception e) {
            System.err.println("Invalid JSON data: " + e.getMessage());
            return 1;
        }

        try (IdempiereClient client = new IdempiereClient(config)) {
            JsonNode updated = client.updateRecord(tableName, id, jsonData);
            ObjectMapper mapper = new ObjectMapper();
            System.out.println("Record updated:");
            System.out.println(mapper.writerWithDefaultPrettyPrinter().writeValueAsString(updated));
            return 0;
        }
    }
}
