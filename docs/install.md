# Install

The three steps of the README's Quick Start, each with a little more detail, and then how to
update and uninstall.

## Requirements

- JDK 25 or newer. The project is tested with [Eclipse Temurin](https://adoptium.net/).
- macOS or Linux.

Windows is not supported yet. The program is plain Java, but the three scripts that build, test
and start it are POSIX shell scripts, and nothing has been tested on Windows (see
[the Windows support issue](https://github.com/sideroots/statusline/issues/1)).

## 1. Download

```sh
git clone https://github.com/sideroots/statusline.git
cd statusline
```

This is the latest version. To stay on a release instead, check out its tag, e.g.
`git checkout v0.1.0`. The [changelog](../CHANGELOG.md) lists the releases.

## 2. Build

```sh
./build.sh
```

The first build downloads the one dependency,
[sideroots/core-java](https://github.com/sideroots/core-java), and builds it from source. It is
the only part of the build that uses the network.

> [!WARNING]
> Run `./build.sh` again after you upgrade or remove the JDK. Until you do, the status line starts
> slower or not at all (see [Troubleshooting](troubleshooting.md)).

To check the build, give it an input by hand:

```sh
echo '{"model":{"display_name":"Opus"},"context_window":{"used_percentage":42}}' | ./run.sh
```

```
Opus | ctx 42%
```

This input has only a model and a context window, so you see two segments.

## 3. Add it to Claude Code

Put this in your user settings (`~/.claude/settings.json`), with the absolute path of your
clone:

```json
{
  "statusLine": {
    "type": "command",
    "command": "/absolute/path/to/statusline/run.sh",
    "refreshInterval": 10
  }
}
```

`refreshInterval` is optional. With it, Claude Code also runs the command every 10 seconds, so
the countdowns stay current while a session is idle.

The status line reads the JSON that Claude Code gives it and prints one line. It reads no file
of Claude Code's, writes no file and opens no network connection.

## Update

```sh
git pull
./build.sh
```

If you checked out a release's tag, check out the newer tag in place of `git pull`.

## Uninstall

Remove the `statusLine` key from your settings and delete the clone.
