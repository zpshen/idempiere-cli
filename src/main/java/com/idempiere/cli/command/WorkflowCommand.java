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
    name = "workflow",
    aliases = {"wf", "approve"},
    description = "Manage workflow approvals and notifications",
    mixinStandardHelpOptions = true,
    subcommands = {
        WorkflowCommand.ListCommand.class,
        WorkflowCommand.ApproveCommand.class,
        WorkflowCommand.RejectCommand.class,
        WorkflowCommand.ForwardCommand.class,
        CommandLine.HelpCommand.class
    }
)
public class WorkflowCommand implements Runnable {

    @Override
    public void run() {
        System.out.println("idp workflow - Workflow Approval Commands");
        System.out.println();
        System.out.println("Subcommands:");
        System.out.println("  list               List pending workflow nodes");
        System.out.println("  approve <id>       Approve a workflow node");
        System.out.println("  reject <id>        Reject a workflow node");
        System.out.println("  forward <id> <to>  Forward to another user");
        System.out.println();
        System.out.println("See 'idp workflow <command> --help' for more info.");
    }

    @Command(name = "list", description = "List pending workflow nodes", mixinStandardHelpOptions = true)
    public static class ListCommand implements Callable<Integer> {
        @ParentCommand private WorkflowCommand parent;
        @Option(names = {"-u", "--user"}, description = "User ID (default: current user)") private String userId;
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
                JsonNode result = (userId != null) ? client.getWorkflowNodes(userId) : client.getWorkflowNodes();
                if (raw) {
                    System.out.println(new ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(result));
                } else {
                    JsonNode nodes = result.get("nodes");
                    if (nodes != null && nodes.isArray()) {
                        System.out.println("Pending workflow nodes (" + nodes.size() + "):");
                        System.out.println();
                        for (JsonNode n : nodes) {
                            int id = n.has("id") ? n.get("id").asInt(0) : 0;
                            String nodeName = n.has("name") ? n.get("name").asText("") : "";
                            String document = n.has("documentNo") ? n.get("documentNo").asText("") : "";
                            String wfName = n.has("workflow") ? n.get("workflow").asText("") : "";
                            String created = n.has("created") ? n.get("created").asText("") : "";
                            String priority = n.has("priority") ? n.get("priority").asText("") : "";
                            System.out.printf("  [%5d] %-20s %s%n", id, document, nodeName);
                            System.out.printf("         WF: %s, Priority: %s, Created: %s%n", wfName, priority, created);
                            System.out.println();
                        }
                    } else {
                        System.out.println("  (no pending nodes)");
                    }
                }
                return 0;
            }
        }
    }

    @Command(name = "approve", description = "Approve a workflow node", mixinStandardHelpOptions = true,
             aliases = {"ok"})
    public static class ApproveCommand implements Callable<Integer> {
        @ParentCommand private WorkflowCommand parent;
        @Parameters(index = "0", description = "Node ID") private String nodeId;
        @Option(names = {"-m", "--msg"}, description = "Approval message") private String message;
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
                JsonNode result = client.approveWorkflowNode(nodeId, message);
                if (raw) {
                    System.out.println(new ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(result));
                } else {
                    System.out.println("✅ Approved node " + nodeId);
                    if (result.has("summary")) System.out.println("  " + result.get("summary").asText());
                }
                return 0;
            }
        }
    }

    @Command(name = "reject", description = "Reject a workflow node", mixinStandardHelpOptions = true,
             aliases = {"no"})
    public static class RejectCommand implements Callable<Integer> {
        @ParentCommand private WorkflowCommand parent;
        @Parameters(index = "0", description = "Node ID") private String nodeId;
        @Option(names = {"-m", "--msg"}, description = "Rejection message") private String message;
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
                JsonNode result = client.rejectWorkflowNode(nodeId, message);
                if (raw) {
                    System.out.println(new ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(result));
                } else {
                    System.out.println("❌ Rejected node " + nodeId);
                    if (result.has("summary")) System.out.println("  " + result.get("summary").asText());
                }
                return 0;
            }
        }
    }

    @Command(name = "forward", description = "Forward workflow node to another user",
             mixinStandardHelpOptions = true, aliases = {"fw"})
    public static class ForwardCommand implements Callable<Integer> {
        @ParentCommand private WorkflowCommand parent;
        @Parameters(index = "0", description = "Node ID") private String nodeId;
        @Parameters(index = "1", description = "Target user ID") private int toUserId;
        @Option(names = {"-m", "--msg"}, description = "Message") private String message;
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
                JsonNode result = client.forwardWorkflowNode(nodeId, toUserId, message);
                if (raw) {
                    System.out.println(new ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(result));
                } else {
                    System.out.println("➡️ Forwarded node " + nodeId + " to user " + toUserId);
                    if (result.has("summary")) System.out.println("  " + result.get("summary").asText());
                }
                return 0;
            }
        }
    }
}
