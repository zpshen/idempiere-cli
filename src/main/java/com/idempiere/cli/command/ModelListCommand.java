package com.idempiere.cli.command;

import com.idempiere.cli.Main;
import com.idempiere.cli.client.IdempiereClient;
import com.idempiere.cli.config.CliConfig;
import com.idempiere.cli.model.ModelListResponse;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParentCommand;

import java.util.concurrent.Callable;

@Command(
    name = "models",
    aliases = {"tables", "entities"},
    description = "List available model tables",
    mixinStandardHelpOptions = true
)
public class ModelListCommand implements Callable<Integer> {

    @CommandLine.ParentCommand
    private Main main;

    @Option(names = {"-f", "--filter"}, description = "Filter by table name")
    private String filter;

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
            ModelListResponse response = client.listModels(filter);

            System.out.println("Available models:");
            System.out.println();

            if (response.getModels() != null && !response.getModels().isEmpty()) {
                for (ModelListResponse.ModelItem model : response.getModels()) {
                    System.out.println("  " + model.toString());
                }
                System.out.println();
                System.out.println("Total: " + response.getModels().size() + " models");
            } else {
                System.out.println("  (no models found)");
            }

            return 0;
        }
    }
}
