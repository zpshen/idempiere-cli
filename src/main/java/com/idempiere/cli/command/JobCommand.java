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
    name = "job",
    description = "List and manage background jobs",
    mixinStandardHelpOptions = true,
    subcommands = {
        JobCommand.ListCommand.class,
        JobCommand.GetCommand.class,
        CommandLine.HelpCommand.class
    }
)
public class JobCommand implements Runnable {

    @Override
    public void run() {
        System.out.println("idp job - Background Job Commands");
        System.out.println();
        System.out.println("Subcommands:");
        System.out.println("  list        List active background jobs");
        System.out.println("  get         Get job details by ID");
        System.out.println();
        System.out.println("See 'idp job <command> --help' for more info.");
    }

    @Command(
        name = "list",
        description = "List active background jobs",
        mixinStandardHelpOptions = true
    )
    public static class ListCommand implements Callable<Integer> {
        @ParentCommand private JobCommand parent;
        @Option(names = {"--config"}) private String configPath;

        @Override
        public Integer call() throws Exception {
            CliConfig config = Main.loadConfig(configPath != null ? configPath : System.getProperty("config.path"));
            if (!config.getAuth().isLoggedIn() || config.getAuth().isTokenExpired()) {
                System.err.println("Not logged in or token expired. Run 'idp login' first.");
                return 1;
            }
            try (IdempiereClient client = new IdempiereClient(config)) {
                JsonNode result = client.listJobs();
                if (result.isArray()) {
                    System.out.println("Active jobs (" + result.size() + "):");
                    System.out.println();
                    for (JsonNode job : result) {
                        int id = job.has("id") ? job.get("id").asInt(0) : 0;
                        String name = job.has("name") ? job.get("name").asText("") : "";
                        String status = job.has("status") ? job.get("status").asText("") : "";
                        String created = job.has("created") ? job.get("created").asText("") : "";
                        System.out.printf("  [%5d] %-30s %-10s %s%n", id, name, status, created);
                    }
                } else {
                    System.out.println(result.toPrettyString());
                }
                return 0;
            }
        }
    }

    @Command(
        name = "get",
        description = "Get job details by ID",
        mixinStandardHelpOptions = true
    )
    public static class GetCommand implements Callable<Integer> {
        @ParentCommand private JobCommand parent;
        @Parameters(index = "0", description = "Job ID (AD_PInstance_ID)") private int id;
        @Option(names = {"--raw"}) private boolean raw;
        @Option(names = {"--config"}) private String configPath;

        @Override
        public Integer call() throws Exception {
            CliConfig config = Main.loadConfig(configPath != null ? configPath : System.getProperty("config.path"));
            if (!config.getAuth().isLoggedIn() || config.getAuth().isTokenExpired()) {
                System.err.println("Not logged in or token expired. Run 'idp login' first.");
                return 1;
            }
            try (IdempiereClient client = new IdempiereClient(config)) {
                JsonNode result = client.getJob(id);
                if (raw) {
                    System.out.println(new ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(result));
                } else {
                    System.out.println("Job [ID: " + id + "]");
                    System.out.println();
                    if (result.has("name")) System.out.println("  Name:      " + result.get("name").asText());
                    if (result.has("status")) System.out.println("  Status:    " + result.get("status").asText());
                    if (result.has("created")) System.out.println("  Created:   " + result.get("created").asText());
                    if (result.has("processed")) System.out.println("  Processed: " + result.get("processed").asText());
                    if (result.has("summary")) System.out.println("  Summary:   " + result.get("summary").asText());
                    if (result.has("log") && result.get("log").isArray()) {
                        System.out.println("  Log:");
                        for (JsonNode log : result.get("log")) {
                            String msg = log.has("log") ? log.get("log").asText() : log.asText();
                            System.out.println("    " + msg);
                        }
                    }
                }
                return 0;
            }
        }
    }
}
