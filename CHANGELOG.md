# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.1.0] - 2026-01-20

### Fixed

- Corrected button label from "Create Script file..." to "Create configuration file..." in the GUI for clarity.

### Added

- Warning message when any of the specificed repositories has more than one branch, informing the user that only the default branch will be processed.

### Removed

- Repositories no longer need to have only one branch.



## [1.0.0] - 2026-01-17

### Added

- Automatically read files from initial repository and commit them to solution repository
- Three-tier configuration system:
  - CLI arguments (highest priority)
  - Properties file auto-loading from solution directory (medium priority)
  - Graphical interface fallback (lowest priority)
- Automatic `.gitignore` management to prevent committing sensitive configuration
- Automatic generation of properties file via GUI
- Verify both initial and solution repositories are valid Git repositories
- Configurable commit message for initial code commit
