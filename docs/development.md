# Development

## Build, test, run

```sh
./build.sh                      # build out/statusline.jar and train out/statusline.aot
./test.sh                       # compile the sources and the tests, and run every suite
./run.sh < samples/input.json   # render the sample input
```

`run.sh` doesn't build, so run `./build.sh` after you change the sources.

## Where things are

- `render/RenderMain.java` is the entry point. It reads the input and prints the segments in the
  order its `main` lists them.
- `render/Segments.java` has one method for each segment.
- `render/Ansi.java` has the color codes, and `render/Printable.java` replaces control characters
  in text from the input.
- `render/test/` has the test suites.
- `tools/Build.java` is the build. `tools/Pin.java` fetches the library, and `tools/Requires.java`
  checks the JDK's version.
- `PIN` names the release and the commit of
  [sideroots/core-java](https://github.com/sideroots/core-java) that the build fetches.

## Adding a segment

1. Write a method in `render/Segments.java`. It returns the segment's text, or empty if the input
   has nothing to show for it.
2. Add its checks to `render/test/SegmentsTest.java`.
3. Add it to the statement in `render/RenderMain.java` that lists the segments.

Claude Code's documentation lists
[the data it sends](https://code.claude.com/docs/en/statusline#available-data).

## Before you change the code

- The sources are Java 25 without preview features. They use only the JDK and
  sideroots/core-java.
- `tools/Requires.java` is the one file in Java 11 syntax, so that an old JDK can run it and say
  which one is needed.
- If a change could slow the start, measure it: several runs before and after, interleaved. The
  first use of a JDK class can cost more than the work itself. That is why the cost is formatted
  without `String.format`.
- No test depends on the time of day. `Segments` is given the current time, and its suite gives
  it a fixed one.
- A fix to the library goes to sideroots/core-java first. `PIN` then moves to the release that
  has it.
- To fetch the library from somewhere other than GitHub, set `CORE_JAVA_SOURCE`.

## Contributing

Contributions are welcome. See the organization's
[contributing guide](https://github.com/sideroots/.github/blob/main/CONTRIBUTING.md) and
[security policy](https://github.com/sideroots/.github/blob/main/SECURITY.md).
