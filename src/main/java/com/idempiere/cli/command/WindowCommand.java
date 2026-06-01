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

import java.util.Iterator;
import java.util.concurrent.Callable;

@Command(
    name = "window",
    aliases = {"win"},
    description = "Query iDempiere windows and tabs",
    mixinStandardHelpOptions = true,
    subcommands = {
        WindowCommand.ListCommand.class,
        WindowCommand.QueryCommand.class,
        WindowCommand.GetCommand.class,
        WindowCommand.TabsCommand.class,
        WindowCommand.FieldsCommand.class,
        CommandLine.HelpCommand.class
    }
)
public class WindowCommand implements Runnable {

    @Override
    public void run() {
        System.out.println("idp window - Window Commands");
        System.out.println();
        System.out.println("Subcommands:");
        System.out.println("  list             List available windows");
        System.out.println("  query <slug>     Query records via a window");
        System.out.println("  get <slug> <id>  Get single window record");
        System.out.println("  tabs <slug>      List tabs for a window");
        System.out.println("  fields <s> <t>   List fields for a tab");
        System.out.println();
        System.out.println("See 'idp window <command> --help' for more info.");
    }

    @Command(name = "list", description = "List available windows", mixinStandardHelpOptions = true)
    public static class ListCommand implements Callable<Integer> {
        @ParentCommand private WindowCommand parent;
        @Option(names = {"-f", "--filter"}) private String filter;
        @Option(names = {"--config"}) private String configPath;

        @Override
        public Integer call() throws Exception {
            CliConfig config = Main.loadConfig(configPath != null ? configPath : System.getProperty("config.path"));
            if (!config.getAuth().isLoggedIn() || config.getAuth().isTokenExpired()) {
                System.err.println("Not logged in or token expired. Run 'idp login' first.");
                return 1;
            }
            try (IdempiereClient client = new IdempiereClient(config)) {
                JsonNode result = client.listWindows(filter, null, null);
                JsonNode windows = result.get("windows");
                if (windows != null && windows.isArray()) {
                    System.out.println("Available windows (" + windows.size() + "):");
                    System.out.println();
                    for (JsonNode w : windows) {
                        String name = w.has("name") ? w.get("name").asText("") : "";
                        String slug = w.has("slug") ? w.get("slug").asText("") : "";
                        int id = w.has("id") ? w.get("id").asInt(0) : 0;
                        String desc = w.has("description") ? w.get("description").asText("") : "";
                        System.out.printf("  [%5d] %-30s %s%n", id, slug, name);
                        if (!desc.isEmpty()) System.out.printf("         %s%n", desc);
                    }
                } else {
                    System.out.println("  (no windows found)");
                }
                return 0;
            }
        }
    }

    @Command(name = "query", description = "Query records via a window", mixinStandardHelpOptions = true)
    public static class QueryCommand implements Callable<Integer> {
        @ParentCommand private WindowCommand parent;
        @Parameters(index = "0", description = "Window slug (from window list)") private String slug;
        @Option(names = {"-f", "--filter"}) private String filter;
        @Option(names = {"--sort"}) private String sortColumn;
        @Option(names = {"--page"}) private int pageNo;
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
                JsonNode result = client.queryWindowRecords(slug, filter, sortColumn, pageNo);
                if (raw) {
                    System.out.println(new ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(result));
                } else {
                    JsonNode records = result.get("records");
                    if (records != null && records.isArray()) {
                        System.out.println("Window: " + slug + " (" + records.size() + " records)");
                        System.out.println();
                        for (JsonNode r : records) {
                            int id = r.has("id") ? r.get("id").asInt(0) : 0;
                            String name = r.has("Name") ? r.get("Name").asText("") : "";
                            String value = r.has("Value") ? r.get("Value").asText("") : "";
                            String docNo = r.has("DocumentNo") ? r.get("DocumentNo").asText("") : "";
                            String displayName = !docNo.isEmpty() ? docNo : (!name.isEmpty() ? name : "");
                            System.out.printf("  [%5d] %s%n", id, displayName);
                        }
                    } else {
                        System.out.println(result.toPrettyString());
                    }
                }
                return 0;
            }
        }
    }

    @Command(name = "get", description = "Get a single window record", mixinStandardHelpOptions = true)
    public static class GetCommand implements Callable<Integer> {
        @ParentCommand private WindowCommand parent;
        @Parameters(index = "0", description = "Window slug") private String slug;
        @Parameters(index = "1", description = "Record ID") private int recordId;
        @Option(names = {"--expand"}, description = "Comma-separated child tabs to expand")
        private String expand;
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
                JsonNode result = client.getWindowRecord(slug, recordId, expand);
                if (raw) {
                    System.out.println(new ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(result));
                } else {
                    System.out.println("Window: " + slug + " [Record: " + recordId + "]");
                    System.out.println();
                    printFields(result, "");
                }
                return 0;
            }
        }

        private void printFields(JsonNode node, String indent) {
            if (node == null || !node.isObject()) return;
            Iterator<String> fields = node.fieldNames();
            while (fields.hasNext()) {
                String field = fields.next();
                if (field.equals("model-name")) continue;
                JsonNode val = node.get(field);
                if (val.isObject() && val.has("identifier") && val.has("id")) {
                    String id = val.get("id").asText("?");
                    String idt = val.get("identifier").asText("?");
                    System.out.printf("%s%-25s : %s (id: %s)%n", indent, field, idt, id);
                } else if (val.isObject() || val.isArray()) {
                    System.out.printf("%s%-25s :%n", indent, field);
                    printFieldsInner(val, indent + "  ");
                } else {
                    System.out.printf("%s%-25s : %s%n", indent, field, format(val));
                }
            }
        }

        private void printFieldsInner(JsonNode node, String indent) {
            if (node.isArray()) {
                for (int i = 0; i < node.size() && i < 5; i++) {
                    printFields(node.get(i), indent + "[" + i + "] ");
                }
                if (node.size() > 5) System.out.println(indent + "... " + (node.size() - 5) + " more");
            } else {
                printFields(node, indent);
            }
        }

        private String format(JsonNode v) {
            if (v == null || v.isNull()) return "-";
            if (v.isBoolean()) return v.asBoolean() ? "Y" : "N";
            return v.asText();
        }
    }

    @Command(name = "tabs", description = "List tabs for a window", mixinStandardHelpOptions = true,
             aliases = {"tab"})
    public static class TabsCommand implements Callable<Integer> {
        @ParentCommand private WindowCommand parent;
        @Parameters(index = "0", description = "Window slug") private String slug;
        @Option(names = {"--config"}) private String configPath;

        @Override
        public Integer call() throws Exception {
            CliConfig config = Main.loadConfig(configPath != null ? configPath : System.getProperty("config.path"));
            if (!config.getAuth().isLoggedIn() || config.getAuth().isTokenExpired()) {
                System.err.println("Not logged in or token expired. Run 'idp login' first.");
                return 1;
            }
            try (IdempiereClient client = new IdempiereClient(config)) {
                JsonNode result = client.getWindowTabs(slug);
                System.out.println("Tabs for window: " + slug);
                System.out.println();
                JsonNode tabs = result.get("tabs");
                if (tabs != null && tabs.isArray()) {
                    for (JsonNode t : tabs) {
                        String name = t.has("name") ? t.get("name").asText("") : "";
                        String tabSlug = t.has("slug") ? t.get("slug").asText("") : "";
                        int seq = t.has("seqNo") ? t.get("seqNo").asInt(0) : 0;
                        String table = t.has("tableName") ? t.get("tableName").asText("") : "";
                        System.out.printf("  [%2d] %-25s slug: %s%n", seq, name, tabSlug);
                        if (!table.isEmpty()) System.out.printf("       table: %s%n", table);
                    }
                } else {
                    System.out.println("  (no tabs found)");
                    System.out.println(result.toPrettyString());
                }
                return 0;
            }
        }
    }

    @Command(name = "fields", description = "List fields for a tab", mixinStandardHelpOptions = true)
    public static class FieldsCommand implements Callable<Integer> {
        @ParentCommand private WindowCommand parent;
        @Parameters(index = "0", description = "Window slug") private String slug;
        @Parameters(index = "1", description = "Tab slug") private String tabSlug;
        @Option(names = {"-f", "--filter"}) private String filter;
        @Option(names = {"--config"}) private String configPath;

        @Override
        public Integer call() throws Exception {
            CliConfig config = Main.loadConfig(configPath != null ? configPath : System.getProperty("config.path"));
            if (!config.getAuth().isLoggedIn() || config.getAuth().isTokenExpired()) {
                System.err.println("Not logged in or token expired. Run 'idp login' first.");
                return 1;
            }
            try (IdempiereClient client = new IdempiereClient(config)) {
                JsonNode result = client.getTabFields(slug, tabSlug, filter);
                JsonNode fields = result.get("fields");
                if (fields != null && fields.isArray()) {
                    System.out.println("Fields for " + slug + " / " + tabSlug + " (" + fields.size() + "):");
                    System.out.println();
                    for (JsonNode f : fields) {
                        String col = f.has("columnName") ? f.get("columnName").asText("") : "";
                        String name = f.has("name") ? f.get("name").asText("") : "";
                        String type = f.has("reference") ? f.get("reference").asText("") : "";
                        boolean mandatory = f.has("mandatory") && f.get("mandatory").asBoolean();
                        int seq = f.has("seqNo") ? f.get("seqNo").asInt(0) : 0;
                        System.out.printf("  [%2d] %-25s %-15s %s%n", seq, col, type, mandatory ? "*" : "");
                        System.out.printf("       -> %s%n", name);
                    }
                } else {
                    System.out.println("  (no fields found)");
                }
                return 0;
            }
        }
    }
}
