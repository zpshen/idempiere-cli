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
import picocli.CommandLine.ParentCommand;

import java.util.concurrent.Callable;

@Command(
    name = "delete",
    aliases = {"rm", "remove", "del"},
    description = "Delete a record",
    mixinStandardHelpOptions = true
)
public class DeleteCommand implements Callable<Integer> {

    @CommandLine.ParentCommand
    private Main main;

    @Parameters(index = "0", description = "Table name (e.g., C_BPartner)")
    private String tableName;

    @Parameters(index = "1", description = "Record ID or UUID")
    private String id;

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
            JsonNode result = client.deleteRecord(tableName, id);
            ObjectMapper mapper = new ObjectMapper();
            System.out.println("Record deleted:");
            System.out.println(mapper.writerWithDefaultPrettyPrinter().writeValueAsString(result));
            return 0;
        }
    }
}
