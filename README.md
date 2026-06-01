# iDempiere CLI

[![Java](https://img.shields.io/badge/Java-17%2B-blue?logo=openjdk)](https://adoptium.net/)
[![Maven](https://img.shields.io/badge/Maven-3.9%2B-C71A36?logo=apachemaven)](https://maven.apache.org/)
[![License](https://img.shields.io/badge/License-GPL--2.0-green)](LICENSE)
[![Picocli](https://img.shields.io/badge/Picocli-4.7.6-22AA66)](https://picocli.info/)
[![Jackson](https://img.shields.io/badge/Jackson-2.15.4-005571)](https://github.com/FasterXML/jackson)

**iDempiere CLI** is a command-line client for interacting with the [iDempiere](https://idempiere.org/) ERP system via its REST API. 

---

## ✨ Features

- **Full-featured CLI client** — login, CRUD, process execution, window browsing, workflow approval
- **Smart login flow** — multi-step authentication with automatic token management
- **Zero external runtime dependencies** — powered by JDK built-in `java.net.http.HttpClient`
- **Fat Jar packaging** — download and run, no setup required
- **Persistent config** — tokens stored locally with automatic expiration detection
- **Dual output mode** — human-readable tables + `--raw`/`--json` for machine consumption
- **AI-friendly design** — structured output optimized for LLM and AI Agent parsing

---

## 📋 Commands

| Module | Command | Description |
|--------|---------|-------------|
| 🔐 **Auth** | `login` | Authenticate and persist token |
| 📊 **Data** | `query` | Query table records |
| | `get` | Get a single record by ID |
| | `create` | Create a new record |
| | `update` | Update an existing record |
| | `delete` | Delete a record |
| | `models` | List all registered model tables |
| 🔄 **Process** | `process list` | List available processes |
| | `process info` | Show process details and parameters |
| | `process run` | Execute a process |
| | `job list` | List background jobs |
| | `job get` | Inspect a background job |
| 🪟 **Window** | `window list` | List available windows |
| | `window query` | Query records through a business window |
| | `window get` | Get a single window record |
| | `window tabs` | List window tab definitions |
| | `window fields` | List tab field definitions |
| ✅ **Workflow** | `workflow list` | List pending approvals |
| | `workflow approve` | Approve a workflow node |
| | `workflow reject` | Reject a workflow node |
| | `workflow forward` | Forward to another approver |

---

## 🚀 Quick Start

### Prerequisites

- **JDK 17+** (JDK 21 recommended)
- **Maven 3.9+**
- An **iDempiere REST API** service (`bxservice/idempiere-rest`)

### Download & Build

```bash
git clone <your-repo-url> idempiere-cli
cd idempiere-cli

# Build with JDK 21
export JAVA_HOME=/path/to/jdk-21.0.1
mvn clean package -q

# Verify
java -jar target/idempiere-cli-1.0.0.jar --help
```

---

## 📖 Usage

### 1️⃣ Login

Supports both interactive and non-interactive modes.

**Interactive** (recommended for first use):
```bash
java -jar target/idempiere-cli-1.0.0.jar \
  -s http://your-server:8080 login
```
The CLI prompts for username and password, then fetches roles, organizations, and warehouses for selection.

**Non-interactive** (for scripts & AI):
```bash
java -jar target/idempiere-cli-1.0.0.jar \
  -s http://your-server:8080 login \
  -u SuperUser -p System -c 11 -r 102 -o 11 -w 103
```

Token is saved to `~/.idempiere-cli/config.json` — subsequent commands reuse it automatically.

### 2️⃣ CRUD Operations

```bash
# List all model tables
java -jar target/idempiere-cli-1.0.0.jar models

# Query records
java -jar target/idempiere-cli-1.0.0.jar query C_Order -t 10

# Filtered query
java -jar target/idempiere-cli-1.0.0.jar query C_Order \
  -f "DateOrdered>2024-01-01" --sort "DateOrdered desc"

# Get single record
java -jar target/idempiere-cli-1.0.0.jar get AD_User 100

# Raw JSON output (AI-friendly)
java -jar target/idempiere-cli-1.0.0.jar get C_Order 1000000 --raw

# Create record
java -jar target/idempiere-cli-1.0.0.jar create C_BPartner \
  -d '{"Name":"New Partner","Value":"NP001"}'

# Update record
java -jar target/idempiere-cli-1.0.0.jar update C_BPartner 1000001 \
  -d '{"Name":"Updated Partner"}'

# Delete record
java -jar target/idempiere-cli-1.0.0.jar delete C_BPartner 1000001
```

### 3️⃣ Process Execution

```bash
# List available processes
java -jar target/idempiere-cli-1.0.0.jar process list

# View process details (including parameter definitions)
java -jar target/idempiere-cli-1.0.0.jar process info "Payment"

# Run a process
java -jar target/idempiere-cli-1.0.0.jar process run "Payment" \
  --record-id 1000000 --json

# Run with parameters
java -jar target/idempiere-cli-1.0.0.jar process run "Payment" \
  --record-id 1000000 -p '{"C_BPartner_ID":1000001}'

# Check background jobs
java -jar target/idempiere-cli-1.0.0.jar job list
java -jar target/idempiere-cli-1.0.0.jar job get 1000015
```

### 4️⃣ Window Queries

```bash
# List all available windows
java -jar target/idempiere-cli-1.0.0.jar window list

# Query via window (intelligent column mapping)
java -jar target/idempiere-cli-1.0.0.jar window query "Sales Order" \
  -f "C_BPartner_ID==1000001" --sort "DateOrdered desc"

# Get window record with child tab expansion
java -jar target/idempiere-cli-1.0.0.jar window get "Sales Order" 1000000 \
  --expand "C_OrderLine"

# Inspect tab and field definitions
java -jar target/idempiere-cli-1.0.0.jar window tabs "Sales Order"
java -jar target/idempiere-cli-1.0.0.jar window fields "Sales Order" "Order Line"
```

### 5️⃣ Workflow Approvals

```bash
# List pending approvals for current user
java -jar target/idempiere-cli-1.0.0.jar workflow list

# Approve a workflow node
java -jar target/idempiere-cli-1.0.0.jar workflow approve 1000010 \
  -m "Reviewed and approved"

# Reject a workflow node
java -jar target/idempiere-cli-1.0.0.jar workflow reject 1000010 \
  -m "Incomplete documents, return for revision"

# Forward to another user
java -jar target/idempiere-cli-1.0.0.jar workflow forward 1000010 102 \
  -m "Please handle"
```

---

## ⚙️ Global Options

| Option | Description |
|--------|-------------|
| `-s, --server <url>` | iDempiere server URL (default: `http://localhost:8080`) |
| `-c, --config <path>` | Config file path (default: `~/.idempiere-cli/config.json`) |
| `-h, --help` | Show this help message |
| `-V, --version` | Print version information |

---

## 🏗️ Project Structure

```
idempiere-cli/
├── pom.xml                    # Maven build config (Java 17)
├── src/main/java/com/idempiere/cli/
│   ├── Main.java              # Entry point & Picocli command registration
│   ├── config/
│   │   └── CliConfig.java     # JSON config persistence
│   ├── client/
│   │   └── IdempiereClient.java  # Core REST API client
│   ├── model/
│   │   ├── LoginResponse.java     # Initial login response
│   │   ├── FullLoginResponse.java # Full auth response (with role/org/warehouse)
│   │   ├── ModelQueryResponse.java # Data query response
│   │   ├── ModelListResponse.java  # Model table listing
│   │   ├── RoleListResponse.java   # Role list response
│   │   └── AuthListResponse.java   # Organization/warehouse list response
│   └── command/
│       ├── LoginCommand.java      # Login command
│       ├── QueryCommand.java      # Table query command
│       ├── GetCommand.java        # Single record command
│       ├── CreateCommand.java     # Record creation command
│       ├── UpdateCommand.java     # Record update command
│       ├── DeleteCommand.java     # Record deletion command
│       ├── ModelListCommand.java  # Model listing command
│       ├── ProcessCommand.java    # Process management (list/info/run)
│       ├── JobCommand.java        # Background job management (list/get)
│       ├── WindowCommand.java     # Window operations (list/query/get/tabs/fields)
│       └── WorkflowCommand.java   # Workflow approvals (list/approve/reject/forward)
└── target/
    └── idempiere-cli-1.0.0.jar   # Fat Jar executable
```

---

## 🔧 Tech Stack

| Technology | Purpose |
|------------|---------|
| **JDK 21** (Java 17 syntax) | Runtime |
| **Picocli 4.7.6** | CLI framework (parsing, autocomplete, help) |
| **Jackson 2.15.4** | JSON serialization/deserialization |
| **java.net.http.HttpClient** | HTTP client (JDK built-in) |
| **maven-shade-plugin** | Fat Jar packaging |
| **JWT** | API authentication token (server-issued) |

---

## 🔗 REST API Reference

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/api/v1/auth/tokens` | POST/PUT | Login / Set session parameters |
| `/api/v1/auth/roles` | GET | List user roles |
| `/api/v1/auth/organizations` | GET | List organizations |
| `/api/v1/auth/warehouses` | GET | List warehouses |
| `/api/v1/models/{tableName}` | GET/POST/PUT/DELETE | Table CRUD |
| `/api/v1/processes` | GET | List processes |
| `/api/v1/processes/{slug}` | GET | Process details |
| `/api/v1/processes/{slug}` | POST | Execute process |
| `/api/v1/processes/jobs` | GET | List background jobs |
| `/api/v1/windows` | GET | List windows |
| `/api/v1/windows/{slug}` | GET | Query window records |
| `/api/v1/windows/{slug}/tabs` | GET | List window tabs |
| `/api/v1/windows/{slug}/tabs/{tabSlug}/fields` | GET | List tab fields |
| `/api/v1/workflow` | GET | Pending approvals |
| `/api/v1/workflow/approve/{nodeId}` | PUT | Approve |
| `/api/v1/workflow/reject/{nodeId}` | PUT | Reject |
| `/api/v1/workflow/forward/{nodeId}` | PUT | Forward |

---

## 📄 License

[GNU General Public License v2.0](LICENSE)

---

## 🤝 Contributing

Issues and pull requests are welcome! If you find a bug or have a feature request, please open an issue first to discuss.
