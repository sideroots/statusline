# Troubleshooting

When something goes wrong, you see one line that starts with `statusline:` in place of the status
line, or no status line at all. Find what you see below.

## No status line

Run the command from your settings by hand, with the sample input:

```sh
/absolute/path/to/statusline/run.sh < /absolute/path/to/statusline/samples/input.json
```

- If it prints a line that starts with `statusline:`, look for that line below.
- If it prints the status line, the problem is in the settings. Check that the path in
  `settings.json` is absolute and that `run.sh` is executable. Claude Code only runs the command
  in a directory you trust, so accept its workspace trust dialog.

`claude --debug` logs what the command writes to standard error.

## `statusline: could not start`

Run `./build.sh`. Most often nothing has been built yet, or the JDK that the last build ran on is
gone.

If the line stays, run the command by hand as in [No status line](#no-status-line). The reason is
on standard error.

## The build fails

- If it says the JDK is too old, install JDK 25 or newer and put it first on your `PATH`, or set
  `JAVA_HOME`.
- If the path of your clone has a `:` in it, move the clone. `:` separates the entries of Java's
  class path.

## `statusline: invalid input`

The text on standard input isn't valid JSON. This happens when you run the command by hand, so
check the input you gave it. The line ends with the place of the error, e.g.
`statusline: invalid input: unexpected end of document at offset 0`.

## `statusline:` and the name of a Java exception

- `NoClassDefFoundError`: the library is missing from `out/`. Run `./build.sh`.
- Any other name is a bug. Please open an issue with the line, the stack trace from standard
  error and, if you can, an input that reproduces it. Replace the real values of the input with
  made-up ones first.

## A segment is missing

A segment with nothing to show is left out, and that is not an error:

- Claude Code sends an effort level only for models that support one.
- It sends rate limits only for claude.ai Pro, Max and Ultra subscribers, or behind a Claude apps
  gateway that sets a spend limit for you, and only after the session's first API response.

Claude Code's documentation lists
[the data it sends](https://code.claude.com/docs/en/statusline#available-data) and when each
field is there.

## The status line is slow

Run `./build.sh`. The startup cache is missing or stale, and the JVM has started without it. You
may also see `[aot]` messages on standard error. [Performance](performance.md) has the numbers.

## Turning the colors off

Set the `NO_COLOR` environment variable to any value that is not empty (see
[no-color.org](https://no-color.org/)). You can do it in the command of your settings:

```json
"command": "NO_COLOR=1 /absolute/path/to/statusline/run.sh"
```
