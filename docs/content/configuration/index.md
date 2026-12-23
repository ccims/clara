# Configuration

The typical configuration for CLARA is in the YAML format.
Below, each available option is explained.
All options with a default value are optional.

::: tip Sensitive Information & Environment Variables
Sensitive information, like usernames and passwords, don't belong into configuration files!
For that reason, each configuration option can be specified by an environment variable.
Instead of the actual value, the BASH-like syntax `${NAME_OF_THE_ENV_VARIABLE}` can be used to specify the environment variable.

Interpolation and specifying default values is possible as well, [just have a look here](https://github.com/sksamuel/hoplite?tab=readme-ov-file#built-in-preprocessors)!
There you can also find other ways to set up the configuration to be effective, like referencing and substituting other parts of the configuration to make it more DRY.
:::

---

## General configuration options

::: details **_app.log-config_** {.config-option}
- Type: Boolean
- Default: false
- Description: Whether the whole configuration that CLARA will use should be logged at startup (at the info-level).
:::

::: details **_app.block-after-finish_** {.config-option}
- Type: Boolean
- Default: false
- Description: Whether the CLARA process should keep running after all exports are finished.
  This is useful when CLARA itself is running e.g. in Kubernetes and the Pod should not terminate because of the automatic restarts.
:::

---

## Configuring the aggregation

### Platform: Kubernetes

::: details **_aggregation.platforms.kubernetes.include-kube-namespaces_** {.config-option}
- Type: Boolean
- Default: false
- Description: Whether the namespaces with the `kube`-prefix should also get scanned by CLARA.
  Must be set to true when every namespace should be scanned, even when **_namespaces_** has the `*`-wildcard.
:::

::: details **_aggregation.platforms.kubernetes.namespaces_** {.config-option}
- Type: List of Strings
- Default: empty List
- Description: List all namespaces which CLARA should scan.
  To just scan all namespaces (except the `kube`-namespaces) set just the `*`-wildcard as the only element.
  The `*` needs to be in quotes.
:::

#### Aggregator: Kubernetes API (optional)

::: details **_aggregation.platforms.kubernetes.aggregators.kube-api.enable_** {.config-option}
- Type: Boolean
- Default: true
- Description: Simple way to disable this aggregator without removing all of its associated configuration.
:::

#### Aggregator: DNS (optional)

::: details **_aggregation.platforms.kubernetes.aggregators.dns.enable_** {.config-option}
- Type: Boolean
- Default: true
- Description: Simple way to disable this aggregator without removing all of its associated configuration.
:::

::: details **_aggregation.platforms.kubernetes.aggregators.dns.logs-since-time_** {.config-option}
- Type: String (formatted as RFC3339, like `2024-01-01T00:00:00Z`)
- Default: empty String
- Description: The DNS aggregator works by analyzing the logs of the Kubernetes DNS server which must be configured to log the queries.
  This option defines how recent the logs must be to be considered by CLARA.
  If this option is just an empty String (the default), all available logs will be used, which can lead to unwanted side effects, like old logs from a previous version of the deployment polluting the recovered architecture.
:::

::: details **_aggregation.platforms.kubernetes.aggregators.dns.use-logs-from-file_** {.config-option}
- Type: Boolean
- Default: false
- Description: Simple way to switch if the DNS logs should be read from a file instead the Kubernetes API directly.
:::

::: details **_aggregation.platforms.kubernetes.aggregators.dns.path-to-dns-logs_** {.config-option}
- Type: String
- Default: empty String
- Description: The DNS aggregator when used with files instead of the API must obtain an absolute path to the file.
:::

#### Aggregator: OpenTelemetry (optional)

::: details **_aggregation.platforms.kubernetes.aggregators.open-telemetry.enable_** {.config-option}
- Type: Boolean
- Default: true
- Description: Simple way to disable this aggregator without removing all of its associated configuration.
:::

::: details **_aggregation.platforms.kubernetes.aggregators.open-telemetry.listen-port_** {.config-option}
- Type: Integer (must be a valid port number)
- Description: The port CLARA will listen to incoming spans sent by an OpenTelemetry collector.
:::

::: details **_aggregation.platforms.kubernetes.aggregators.open-telemetry.listen-duration_** {.config-option}
- Type: String ([format here](https://github.com/sksamuel/hoplite?tab=readme-ov-file#duration-formats))
- Description: Amount of time CLARA should listen to incoming spans sent by an OpenTelemetry collector.
:::

#### Aggregator: syft-sbom (optional)

::: details **_aggregation.platforms.kubernetes.aggregators.syft-sbom.enable_** {.config-option}
- Type: Boolean
- Default: true
- Description: Simple way to disable this aggregator without removing all of its associated configuration.
:::

::: details **_aggregation.platforms.kubernetes.aggregators.syft-sbom.sbom-file-path_** {.config-option}
- Type: String (a valid relative or absolute path e.g. "sbom/")
- Description: The path where CLARA stores the generated SPDX-JSON files.
:::

::: details **_aggregation.platforms.kubernetes.aggregators.syft-sbom.use-stored-sbom-files_** {.config-option}
- Type: Boolean
- Default: false
- Description: States if the SPDX-JSON files for aggregating the libraries should be newly generated or not.
:::

---

## Configuring the merge

::: details **_merge.comparison-strategy_** {.config-option}
- Type: String (one of `Equals`, `Prefix`, `Suffix`, `Contains`)
- Description: Strategy for matching names of components aggregated by different aggregators.
  `Equals` needs the same names, `Prefix` and `Suffix` need to have matching strings on the start or the end respectively, `Contains` needs that one string is part of the other.
:::

::: details **_merge.show-messaging-communications-directly_** {.config-option}
- Type: Boolean
- Description: If `true`, CLARA will define communications that go via a message broker directly between the components and removes the communications to the message broker. If `false` it show the communications via the message broker. 
:::

---

## Configuring the filter

::: details **_filter.remove-component-endpoints_** {.config-option}
- Type: Boolean
- Default: false
- Description: If `true`, the endpoints of the components are filtered out before the export, to improve visibility in complex architectures.
:::

::: details **_filter.remove-component-versions_** {.config-option}
- Type: Boolean
- Default: false
- Description: If `true`, the versions of the components are filtered out before the export, to reduce updates when components are often released.
:::

::: details **_filter.remove-components-by-names_** {.config-option}
- Type: List of Strings
- Default: empty List
- Description: list of components that should be filtered out before the export (e.g. otel-collector-service).
:::

---

## Configuring the export

::: details **_export.on-empty_** {.config-option}
- Type: Boolean
- Default: false
- Description: If `true`, CLARA will export the recovered architecture using the enabled exporters, even if the architecture is completely empty.
  This could be useful for debugging purposes.
:::

### Exporter: GraphViz (optional)

::: details **_export.exporters.graphviz.enable_** {.config-option}
- Type: Boolean
- Default: true
- Description: Simple way to disable this exporter without removing all of its associated configuration.
:::

::: details **_export.exporters.graphviz.output-type_** {.config-option}
- Type: String (one of `BMP`, `DOT`, `GIF`, `JPG`, `JPEG`, `JSON`, `PDF`, `PNG`, `SVG`, `TIFF`)
- Description: Output format of the export. `SVG` is known to work well and in most situations the best choice.
:::

::: details **_export.exporters.graphviz.output-file_** {.config-option}
- Type: String
- Description: The file location (absolute or relative path) of the GraphViz output.
- Example: `generated/architecture.svg`
:::

### Exporter: Gropius (optional)

::: details **_export.exporters.gropius.enable_** {.config-option}
- Type: Boolean
- Default: true
- Description: Simple way to disable this exporter without removing all of its associated configuration.
:::

::: details **_export.exporters.gropius.project-id_** {.config-option}
- Type: String
- Description: The ID of the Gropius-project to export the recovered architecture to.
:::

::: details **_export.exporters.gropius.graphql-backend-url_** {.config-option}
- Type: String (a valid URL)
- Description: The URL where CLARA can interact with the GraphQL-API of Gropius.
:::

:::: details **_export.exporters.gropius.graphql-backend-authentication_** {.config-option-multi}
::: details **_export.exporters.gropius.graphql-backend-authentication.authentication-url_** {.config-option}
- Type: String (a valid URL)
- Description: The URL where CLARA can obtain an authentication token from the Gropius-backend via client credentials.
:::

::: details **_export.exporters.gropius.graphql-backend-authentication.client-id_** {.config-option}
- Type: String
- Description: The OAuth client ID for obtaining an authentication token.
:::

::: details **_export.exporters.gropius.graphql-backend-authentication.client-secret_** {.config-option}
- Type: String
- Description: The OAuth client ID's secret for obtaining an authentication token.
:::
::::

::: details **_export.exporters.gropius.component-handling_** {.config-option}
- Type: String (one of `Delete` or `Modify`)
- Description: The mode how should be dealt with already existing components. Delete deletes and re-creates the old one, modify changes attributes.
:::

::: details **_export.exporters.gropius.export-libraries_** {.config-option}
- Type: Boolean
- Default: true
- Description: Simple way to disable exporting libraries, as this is a data-intensive process and not always wanted.
:::

---

## A full example config

```yaml
app:
  log-config: true
  block-after-finish: false

aggregation:
  platforms:
    kubernetes:
      include-kube-namespaces: false
      namespaces:
        - abc
        - xyz
      aggregators:
        kube-api:
          enable: true
        dns:
          enable: true
          logs-since-time: 2024-02-01T00:00:00Z
        open-telemetry:
          enable: true
          listen-port: 7878
          listen-duration: 45 minutes
        syft-sbom:
          enable: true
          sbom-file-path: sbom/
          use-stored-sbom-files: false

merge:
  comparison-strategy: Equals
  show-messaging-communications-directly: true

filter:
  remove-component-endpoints: false
  remove-components-by-names:
    - otel-collector-service

export:
  on-empty: false
  exporters:
    graphviz:
      enable: true
      output-type: SVG
      output-file: generated/architecture.svg
    gropius:
      enable: true
      project-id: aaaaaaaa-1111-bbbb-2222-cccccccccccc
      graphql-backend-url: http://my.backend.com:8080/graphql
      graphql-backend-authentication:
        authentication-url: http://my.backend.com:3000/authenticate/oauth/xxxxxxxx-1111-yyyy-2222-zzzzzzzzzzzz/token
        client-id: ${CLARA_GROPIUS_GRAPHQL_CLIENT_ID}
        client-secret: ${CLARA_GROPIUS_GRAPHQL_CLIENT_SECRET}
```
