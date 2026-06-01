package com.idempiere.cli.command;

import com.idempiere.cli.Main;
import com.idempiere.cli.client.IdempiereClient;
import com.idempiere.cli.config.CliConfig;
import com.idempiere.cli.model.*;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParentCommand;

import java.util.Scanner;
import java.util.concurrent.Callable;

@Command(
    name = "login",
    description = "Login to iDempiere and save authentication token",
    mixinStandardHelpOptions = true
)
public class LoginCommand implements Callable<Integer> {

    @ParentCommand
    private Main main;

    @Option(names = {"-u", "--user"}, description = "Username", interactive = true)
    private String userName;

    @Option(names = {"-p", "--password"}, description = "Password", interactive = true, arity = "0..1")
    private String password;

    @Option(names = {"-c", "--client"}, description = "Client ID or name")
    private String clientId;

    @Option(names = {"-r", "--role"}, description = "Role ID or name")
    private String roleId;

    @Option(names = {"-o", "--org"}, description = "Organization ID or name")
    private String orgId;

    @Option(names = {"-w", "--warehouse"}, description = "Warehouse ID or name")
    private String warehouseId;

    @Option(names = {"--config"}, description = "Config file path")
    private String configPath;

    @Override
    public Integer call() throws Exception {
        CliConfig config = Main.loadConfig(
            configPath != null ? configPath : System.getProperty("config.path"),
            main.getServerUrl());
        String serverUrl = config.getServerUrl();

        System.out.println("iDempiere Login");
        System.out.println("Server: " + serverUrl);
        System.out.println();

        try (IdempiereClient client = new IdempiereClient(config)) {

            // Step 1: Initial login
            Scanner scanner = new Scanner(System.in);
            if (userName == null) {
                System.out.print("Username: ");
                userName = scanner.nextLine().trim();
            }
            if (password == null) {
                System.out.print("Password: ");
                // In a real terminal, you'd use System.console().readPassword()
                password = scanner.nextLine().trim();
            }

            System.out.println();
            System.out.print("Authenticating... ");
            LoginResponse loginResp = client.login(userName, password);
            System.out.println("OK");

            // Update config with initial token
            config.getAuth().setToken(loginResp.getToken());
            config.getAuth().setUserName(userName);
            Main.saveConfig(config, configPath);

            // Step 2: Select client
            LoginResponse.ClientItem[] clients = loginResp.getClients();
            int selectedClientId;
            if (clients.length == 1) {
                selectedClientId = clients[0].getId();
                System.out.println("Client: " + clients[0].getName() + " (ID: " + selectedClientId + ")");
            } else if (clientId != null) {
                // Try parsing as ID or name
                selectedClientId = resolveClientId(clientId, clients);
            } else {
                System.out.println("Available clients:");
                for (int i = 0; i < clients.length; i++) {
                    System.out.println("  " + (i + 1) + ". " + clients[i].getName() + " (ID: " + clients[i].getId() + ")");
                }
                System.out.print("Select client (1-" + clients.length + "): ");
                int choice = Integer.parseInt(scanner.nextLine().trim()) - 1;
                selectedClientId = clients[choice].getId();
            }

            // Step 3: Select role
            System.out.print("Loading roles... ");
            RoleListResponse rolesResp = client.getRoles(selectedClientId);
            System.out.println("OK");

            int selectedRoleId;
            if (rolesResp.getRoles().length == 1) {
                selectedRoleId = rolesResp.getRoles()[0].getId();
                System.out.println("Role: " + rolesResp.getRoles()[0].getName() + " (ID: " + selectedRoleId + ")");
            } else if (roleId != null) {
                selectedRoleId = resolveRoleId(roleId, rolesResp.getRoles());
            } else {
                System.out.println("Available roles:");
                RoleListResponse.RoleItem[] roles = rolesResp.getRoles();
                for (int i = 0; i < roles.length; i++) {
                    System.out.println("  " + (i + 1) + ". " + roles[i].getName() + " (ID: " + roles[i].getId() + ")");
                }
                System.out.print("Select role (1-" + roles.length + "): ");
                int choice = Integer.parseInt(scanner.nextLine().trim()) - 1;
                selectedRoleId = roles[choice].getId();
            }

            // Step 4: Select organization
            System.out.print("Loading organizations... ");
            AuthListResponse orgsResp = client.getOrganizations(selectedClientId, selectedRoleId);
            System.out.println("OK");

            int selectedOrgId;
            if (orgsResp.getOrganizations().isEmpty()) {
                selectedOrgId = 0;
            } else if (orgsResp.getOrganizations().size() == 1) {
                selectedOrgId = orgsResp.getOrganizations().get(0).getId();
                System.out.println("Organization: " + orgsResp.getOrganizations().get(0).getName()
                    + " (ID: " + selectedOrgId + ")");
            } else if (orgId != null) {
                selectedOrgId = resolveNamedItemId(orgId, orgsResp.getOrganizations());
            } else {
                System.out.println("Available organizations:");
                AuthListResponse.NamedItem[] orgs = orgsResp.getOrganizations()
                    .toArray(new AuthListResponse.NamedItem[0]);
                for (int i = 0; i < orgs.length; i++) {
                    System.out.println("  " + (i + 1) + ". " + orgs[i].getName() + " (ID: " + orgs[i].getId() + ")");
                }
                System.out.print("Select organization (1-" + orgs.length + "): ");
                int choice = Integer.parseInt(scanner.nextLine().trim()) - 1;
                selectedOrgId = orgs[choice].getId();
            }

            // Step 5: Select warehouse (optional)
            System.out.print("Loading warehouses... ");
            AuthListResponse whResp = client.getWarehouses(selectedClientId, selectedRoleId, selectedOrgId);
            System.out.println("OK");

            int selectedWhId = 0;
            if (whResp.getWarehouses() != null && !whResp.getWarehouses().isEmpty()) {
                if (whResp.getWarehouses().size() == 1) {
                    selectedWhId = whResp.getWarehouses().get(0).getId();
                } else if (warehouseId != null) {
                    selectedWhId = resolveNamedItemId(warehouseId, whResp.getWarehouses());
                } else {
                    System.out.println("Available warehouses:");
                    AuthListResponse.NamedItem[] whs = whResp.getWarehouses()
                        .toArray(new AuthListResponse.NamedItem[0]);
                    for (int i = 0; i < whs.length; i++) {
                        System.out.println("  " + (i + 1) + ". " + whs[i].getName() + " (ID: " + whs[i].getId() + ")");
                    }
                    System.out.print("Select warehouse (0=none, 1-" + whs.length + "): ");
                    int choice = Integer.parseInt(scanner.nextLine().trim());
                    if (choice > 0) selectedWhId = whs[choice - 1].getId();
                }
            }

            // Step 6: Complete login
            System.out.print("Completing login... ");
            FullLoginResponse fullResp = client.setLoginParameters(
                selectedClientId, selectedRoleId, selectedOrgId, selectedWhId);
            System.out.println("OK");
            System.out.println();

            // Save complete config
            config.getAuth().setToken(fullResp.getToken());
            config.getAuth().setRefreshToken(fullResp.getRefreshToken());
            config.getAuth().setClientId(fullResp.getClientId());
            config.getAuth().setRoleId(fullResp.getRoleId());
            config.getAuth().setOrgId(fullResp.getOrganizationId());
            config.getAuth().setWarehouseId(fullResp.getWarehouseId());
            // Parse token expiry from JWT token
            config.getAuth().setExpiresAt(parseJwtExpiry(fullResp.getToken()));
            Main.saveConfig(config, configPath);

            System.out.println("Login successful!");
            System.out.println("  User: " + userName);
            System.out.println("  Role: " + getRoleName(rolesResp.getRoles(), selectedRoleId));
            System.out.println("  Token expires: " + (config.getAuth().getExpiresAt() != null
                ? new java.util.Date(config.getAuth().getExpiresAt() * 1000).toString()
                : "unknown"));

            return 0;
        }
    }

    private int resolveClientId(String input, LoginResponse.ClientItem[] clients) {
        // Try numeric ID first
        try {
            return Integer.parseInt(input);
        } catch (NumberFormatException ignored) {}

        // Try name match
        for (LoginResponse.ClientItem c : clients) {
            if (c.getName().equalsIgnoreCase(input)) return c.getId();
        }
        throw new IllegalArgumentException("Client not found: " + input);
    }

    private int resolveRoleId(String input, RoleListResponse.RoleItem[] roles) {
        try {
            return Integer.parseInt(input);
        } catch (NumberFormatException ignored) {}

        for (RoleListResponse.RoleItem r : roles) {
            if (r.getName().equalsIgnoreCase(input)) return r.getId();
        }
        throw new IllegalArgumentException("Role not found: " + input);
    }

    private int resolveNamedItemId(String input, java.util.List<AuthListResponse.NamedItem> items) {
        try {
            return Integer.parseInt(input);
        } catch (NumberFormatException ignored) {}

        for (AuthListResponse.NamedItem item : items) {
            if (item.getName().equalsIgnoreCase(input)) return item.getId();
        }
        throw new IllegalArgumentException("Item not found: " + input);
    }

    private String getRoleName(RoleListResponse.RoleItem[] roles, int roleId) {
        for (RoleListResponse.RoleItem r : roles) {
            if (r.getId() == roleId) return r.getName();
        }
        return String.valueOf(roleId);
    }

    /**
     * Parse the expiry timestamp from the JWT payload (without verification).
     */
    private Long parseJwtExpiry(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length < 2) return null;
            byte[] decoded = java.util.Base64.getUrlDecoder().decode(parts[1]);
            String json = new String(decoded, java.nio.charset.StandardCharsets.UTF_8);
            com.fasterxml.jackson.databind.ObjectMapper m = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode node = m.readTree(json);
            if (node.has("exp")) {
                return node.get("exp").asLong();
            }
        } catch (Exception ignored) {}
        return null;
    }
}
