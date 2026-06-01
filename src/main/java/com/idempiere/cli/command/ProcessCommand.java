package com.idempiere.cli.command;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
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
    name = "process",
    aliases = {"proc"},
    description = "List, view and run iDempiere processes",
    mixinStandardHelpOptions = true,
    subcommands = {
        ProcessCommand.ListCommand.class,
        ProcessCommand.InfoCommand.class,
        ProcessCommand.RunCommand.class,
        CommandLine.HelpCommand.class
    }
)
public class ProcessCommand implements Runnable {

    @Override
    public void run() {
        System.out.println("idp process - iDempiere Process Commands");
        System.out.println();
        System.out.println("Subcommands:");
        System.out.println("  list        List available processes");
        System.out.println("  info        Show process details and parameters");
        System.out.println("  run         Execute a process");
        System.out.println();
        System.out.println("See 'idp process <command> --help' for more info.");
    }

    // ====== ListCommand ======
    @Command(
        name = "list",
        description = "List available processes",
        mixinStandardHelpOptions = true
    )
    public static class ListCommand implements Callable<Integer> {

        @ParentCommand
        private ProcessCommand parent;

        @Option(names = {"-f", "--filter"}, description = "Filter by process name")
        private String filter;

        @Option(names = {"--config"}, description = "Config file path")
        private String configPath;

        @Override
        public Integer call() throws Exception {
            CliConfig config = Main.loadConfig(configPath != null ? configPath : System.getProperty("config.path"));
            if (!config.getAuth().isLoggedIn() || config.getAuth().isTokenExpired()) {
                System.err.println("Not logged in or token expired. Run 'idp login' first.");
                return 1;
            }
            try (IdempiereClient client = new IdempiereClient(config)) {
                JsonNode result = client.listProcesses(filter);
                JsonNode processes = result.get("processes");
                if (processes != null && processes.isArray()) {
                    System.out.println("Available processes (" + processes.size() + "):");
                    System.out.println();
                    for (JsonNode p : processes) {
                        String slug = p.has("value") ? p.get("value").asText("") : "";
                        String name = p.has("name") ? p.get("name").asText("") : "";
                        int id = p.has("id") ? p.get("id").asInt(0) : 0;
                        String desc = p.has("description") ? p.get("description").asText("") : "";
                        System.out.printf("  [%5d] %-30s %s%n", id, slug, name);
                        if (!desc.isEmpty()) {
                            System.out.printf("         %s%n", desc);
                        }
                    }
                } else {
                    System.out.println("  (no processes found)");
                }
                return 0;
            }
        }
    }

    // ====== InfoCommand ======
    @Command(
        name = "info",
        description = "Show process details and parameters",
        mixinStandardHelpOptions = true
    )
    public static class InfoCommand implements Callable<Integer> {

        @ParentCommand
        private ProcessCommand parent;

        @Parameters(index = "0", description = "Process slug (from process list)")
        private String slug;

        @Option(names = {"--config"}, description = "Config file path")
        private String configPath;

        @Override
        public Integer call() throws Exception {
            CliConfig config = Main.loadConfig(configPath != null ? configPath : System.getProperty("config.path"));
            if (!config.getAuth().isLoggedIn() || config.getAuth().isTokenExpired()) {
                System.err.println("Not logged in or token expired. Run 'idp login' first.");
                return 1;
            }
            try (IdempiereClient client = new IdempiereClient(config)) {
                JsonNode result = client.getProcess(slug);
                System.out.println("Process: " + slug);
                System.out.println();
                if (result.has("name")) System.out.println("  Name:        " + result.get("name").asText());
                if (result.has("description")) System.out.println("  Description: " + result.get("description").asText());
                if (result.has("help")) System.out.println("  Help:        " + result.get("help").asText());
                System.out.println();

                JsonNode params = result.get("parameters");
                if (params != null && params.isArray() && params.size() > 0) {
                    System.out.println("  Parameters (" + params.size() + "):");
                    for (JsonNode p : params) {
                        String seq = p.has("seqNo") ? p.get("seqNo").asText() : "";
                        String col = p.has("columnName") ? p.get("columnName").asText("") : "";
                        String ptype = p.has("reference") ? p.get("reference").asText("") : "";
                        boolean mandatory = p.has("mandatory") && p.get("mandatory").asBoolean();
                        String def = p.has("defaultValue") ? p.get("defaultValue").asText("") : "";
                        String pname = p.has("name") ? p.get("name").asText("") : "";
                        System.out.printf("    [%s] %-25s %s%s%n", seq, col, ptype, mandatory ? " *required" : "");
                        System.out.printf("           -> %s%n", pname);
                        if (!def.isEmpty()) System.out.printf("           default: %s%n", def);
                    }
                } else {
                    System.out.println("  (no parameters)");
                }
                return 0;
            }
        }
    }

    // ====== RunCommand ======
    @Command(
        name = "run",
        description = "Execute a process",
        mixinStandardHelpOptions = true
    )
    public static class RunCommand implements Callable<Integer> {

        @ParentCommand
        private ProcessCommand parent;

        @Parameters(index = "0", description = "Process slug (from process list)")
        private String slug;

        @Option(names = {"-p", "--param"}, description = "Process parameters as JSON")
        private String params;

        @Option(names = {"--record-id"}, description = "Record ID to run process on")
        private Integer recordId;

        @Option(names = {"--table-id"}, description = "Table ID (AD_Table_ID)")
        private Integer tableId;

        @Option(names = {"--model-name"}, description = "Table name")
        private String modelName;

        @Option(names = {"--report-type"}, description = "Report type: HTML, CSV, PDF, XLS")
        private String reportType;

        @Option(names = {"--is-summary"}, description = "Summary report")
        private boolean isSummary;

        @Option(names = {"--print-format-id"}, description = "Print format ID")
        private Integer printFormatId;

        @Option(names = {"--raw"}, description = "Output raw JSON")
        private boolean raw;

        @Option(names = {"--config"}, description = "Config file path")
        private String configPath;

        @Override
        public Integer call() throws Exception {
            CliConfig config = Main.loadConfig(configPath != null ? configPath : System.getProperty("config.path"));
            if (!config.getAuth().isLoggedIn() || config.getAuth().isTokenExpired()) {
                System.err.println("Not logged in or token expired. Run 'idp login' first.");
                return 1;
            }
            ObjectMapper mapper = new ObjectMapper();
            ObjectNode body = mapper.createObjectNode();
            if (params != null && !params.isEmpty()) {
                JsonNode pn = mapper.readTree(params);
                if (pn.isObject()) pn.fieldNames().forEachRemaining(f -> body.set(f, pn.get(f)));
            }
            if (recordId != null) body.put("record-id", recordId);
            if (tableId != null) body.put("table-id", tableId);
            if (modelName != null) body.put("model-name", modelName);
            if (reportType != null) body.put("report-type", reportType);
            if (isSummary) body.put("is-summary", true);
            if (printFormatId != null) body.put("print-format-id", printFormatId);

            try (IdempiereClient client = new IdempiereClient(config)) {
                JsonNode result = client.runProcess(slug, body.toString());
                if (raw) {
                    System.out.println(mapper.writerWithDefaultPrettyPrinter().writeValueAsString(result));
                } else {
                    System.out.println("Process executed: " + slug);
                    System.out.println();
                    if (result.has("summary")) System.out.println("  Summary:   " + result.get("summary").asText());
                    if (result.has("instanceId")) System.out.println("  Instance:  " + result.get("instanceId").asInt());
                    if (result.has("log") && result.get("log").isArray()) {
                        System.out.println("  Log:");
                        for (JsonNode entry : result.get("log")) {
                            if (entry.has("log")) System.out.println("    " + entry.get("log").asText());
                        }
                    }
                    if (result.has("output")) System.out.println("  Output:    " + result.get("output").asText());
                }
                return 0;
            }
        }
    }
}
