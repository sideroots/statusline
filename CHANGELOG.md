# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html). While the
version is 0.x, anything may change between releases.

## [0.1.0] - 2026-12-13

### Added

- A status line for Claude Code. On one line it shows the model and the reasoning effort, the
  five-hour and seven-day rate limits with the time until each resets, the context window and
  the session's cost. Each percentage is green, yellow or red.
- Support for the `NO_COLOR` environment variable.
- `build.sh`, `run.sh` and `test.sh`, which need JDK 25 or newer.

[0.1.0]: https://github.com/sideroots/statusline/releases/tag/v0.1.0
