<div align="center">

<a href="https://github.com/sideroots"><img alt="sideroots" width="150"
  src="https://raw.githubusercontent.com/sideroots/.github/main/profile/sideroots-mark.svg"></a>

# statusline

**A small [status line](https://code.claude.com/docs/en/statusline) for Claude Code CLI,
written in Java.**

[![CI][ci-badge]][ci] [![Release][release-badge]](CHANGELOG.md)
[![Java 25+][java-badge]](docs/install.md#requirements) [![License: MIT][license-badge]](LICENSE)

</div>

<img src="docs/default.png" width="583"
  alt="Opus 5.5 HIGH | 5h 31%(2h14m) | 7d 68%(3d+4h) | ctx 42% | $12.35, with 31% and 42% in green and 68% in yellow">

> [!TIP]
> Each percentage is green below 50%, yellow from 50% to 79% and red at 80% or more.

## Table of Contents

- [Segments](#segments)
- [Quick Start](#quick-start)
- [Changing the line](#changing-the-line)
- [Install, update and uninstall](docs/install.md)
- [Troubleshooting](docs/troubleshooting.md)
- [Performance](docs/performance.md)
- [Development](docs/development.md)
- [Contributing](#contributing)

## Segments

| Segment         | What it shows                                                                     |
| --------------- | --------------------------------------------------------------------------------- |
| `Opus 5.5 HIGH` | The model's name and the reasoning effort                                         |
| `5h 31%(2h14m)` | How much of the five-hour rate limit window is used, and the time until it resets |
| `7d 68%(3d+4h)` | The same for the seven-day window                                                 |
| `ctx 42%`       | How full the context window is                                                    |
| `$12.35`        | The session's estimated cost in dollars                                           |

## Quick Start

1. Download it:

   ```sh
   git clone https://github.com/sideroots/statusline.git
   ```

2. Build it:

   ```sh
   cd statusline
   ./build.sh
   ```

3. Add it to your Claude Code user settings (`~/.claude/settings.json`), with the absolute path
   of your clone:

   ```json
   {
     "statusLine": {
       "type": "command",
       "command": "/absolute/path/to/statusline/run.sh",
       "refreshInterval": 10
     }
   }
   ```

> [!NOTE]
> See [docs/install.md](docs/install.md) for the complete overview of the installation: the
> requirements, what the build does, how to try the status line without Claude Code, and how
> to update and uninstall it.

## Changing the line

The line is put together by one statement in [`render/RenderMain.java`](render/RenderMain.java):

```java
print(join(segments.model(), // Opus 5.5 HIGH
        segments.fiveHour(), // 5h 31%(2h14m)
        segments.sevenDay(), // 7d 68%(3d+4h)
        segments.context(), // ctx 42%
        segments.cost())); // $12.35
```

To change the order or leave a segment out, edit that statement and run `./build.sh`. The
segments are the methods of [`render/Segments.java`](render/Segments.java), so a new segment is a
new method there. Claude Code's documentation lists
[the data it sends](https://code.claude.com/docs/en/statusline#available-data), which is what a
segment can show.

## Contributing

Contributions are welcome. [docs/development.md](docs/development.md) says how the project is
built and tested, and [samples/input.json](samples/input.json) is an input to start a bug report
from. See also the organization's
[contributing guide](https://github.com/sideroots/.github/blob/main/CONTRIBUTING.md) and
[security policy](https://github.com/sideroots/.github/blob/main/SECURITY.md).

## License

[MIT](LICENSE).

This is an independent project, not affiliated with or endorsed by Anthropic.

[ci]: https://github.com/sideroots/statusline/actions/workflows/ci.yml
[ci-badge]: https://github.com/sideroots/statusline/actions/workflows/ci.yml/badge.svg
[release-badge]: https://img.shields.io/github/v/tag/sideroots/statusline?label=release&sort=semver
[java-badge]: https://img.shields.io/badge/Java-25%2B-blue
[license-badge]: https://img.shields.io/github/license/sideroots/statusline
