package com.idempiere.cli;

import com.idempiere.cli.command.*;
import com.idempiere.cli.config.CliConfig;
import picocli.CommandLine;
import picocli.CommandLine.Command;

@Command(
    name = "idp",
    version = "1.0.0",
    description = "iDempiere REST API Command Line Interface",
    mixinStandardHelpOptions = true,
    subcommands = {
        LoginCommand.class,
        QueryCommand.class,
        GetCommand.class,
        CreateCommand.class,
        UpdateCommand.class,
        DeleteCommand.class,
        ModelListCommand.class,
        ProcessCommand.class,
        JobCommand.class,
        WindowCommand.class,
        WorkflowCommand.class,
        CommandLine.HelpCommand.class
    }
)
public class Main implements Runnable {

    @CommandLine.Option(
        names = {"-s", "--server"},
        description = "iDempiere server URL (default: ${DEFAULT-VALUE})"
    )
    private String serverUrl = CliConfig.DEFAULT_SERVER_URL;

    @CommandLine.Option(
        names = {"-c", "--config"},
        description = "Config file path"
    )
    private String configPath;

    public static void main(String[] args) {
        int exitCode = new CommandLine(new Main())
            .setExecutionExceptionHandler(new CommandLine.IExecutionExceptionHandler() {
                @Override
                public int handleExecutionException(Exception ex, CommandLine cmd, CommandLine.ParseResult parseResult) {
                    System.err.println("Error: " + ex.getMessage());
                    if (ex.getCause() != null) {
                        System.err.println("Cause: " + ex.getCause().getMessage());
                    }
                    return cmd.getExitCodeExceptionMapper() != null
                        ? cmd.getExitCodeExceptionMapper().getExitCode(ex)
                        : 1;
                }
            })
            .execute(args);
        System.exit(exitCode);
    }

    @Override
    public void run() {
        CommandLine.usage(this, System.out);
    }

    public static CliConfig loadConfig(String configPath) {
        CliConfig config = CliConfig.load(configPath);
        return config;
    }

    /**
     * Load config and override server URL if specified via -s option.
     */
    public static CliConfig loadConfig(String configPath, String serverUrlOverride) {
        CliConfig config = CliConfig.load(configPath);
        if (serverUrlOverride != null && !serverUrlOverride.equals(CliConfig.DEFAULT_SERVER_URL)) {
            config.setServerUrl(serverUrlOverride);
        }
        return config;
    }

    public static void saveConfig(CliConfig config, String configPath) {
        CliConfig.save(config, configPath != null ? configPath : CliConfig.getDefaultConfigPath());
    }

    public String getServerUrl() { return serverUrl; }
    public String getConfigPath() { return configPath; }
}
