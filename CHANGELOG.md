# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.4.0](https://github.com/raul-izquierdo/merge-gits/compare/v1.3.0...v1.4.0) - 2026/11/06

### BREAKING CHANGES


### Added

- Checks if the initial repository has uncommitted changes before merging. If uncommitted changes are detected, the merge process is aborted and an error message is displayed. This ensures that the initial repository is in a clean state before proceeding with the merge.

### Changed

- Update README to clarify commit behavior and add emphasis on repository state

## [1.3.0](https://github.com/raul-izquierdo/merge-gits/compare/v1.2.0...v1.3.0) - 2026/03/07


### Changed

- The solution code is left unstaged after the initial commit (in previous versions, it was staged but not committed). This allows users to review the changes before committing, providing more control over the commit process.

## [1.2.0](https://github.com/raul-izquierdo/merge-gits/compare/v1.1.1...v1.2.0) - 2026/03/03

### Added

- The configuration file now stores repository paths as relative to the solution repository, improving portability across different machines and directory structures. If the initial repository is on a different drive, it will be stored as an absolute path.

### Changed

- ui: Update user prompt for proceeding with merge to clarify options

### Fixed

- fix: Improve validation logic for repository paths and commit messages
- fix: Add location info in illegal arguments detection

## [1.1.1](https://github.com/raul-izquierdo/merge-gits/compare/v1.1.0...v1.1.1) - 2026/02/23

### Fixed

- fix: Print errors in ConfigurationFileManager

## [1.1.0] - 2026-01-20

### Fixed

- When errors in configuration file were detected, the program would not print them and would exit. Now, it prints the errors before exiting.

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
