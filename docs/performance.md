# Performance

One render takes about 31 ms on an Apple M4 Pro. Claude Code starts the command again at every
update, so nearly all of that time is the JVM starting.

To make the start shorter, `build.sh` records a startup cache
([JEP 483](https://openjdk.org/jeps/483), [JEP 514](https://openjdk.org/jeps/514)) and `run.sh`
starts the JVM with it. The cache works only with the jar and the JDK it was made with:

| Case                                         | Median  | 10th to 90th percentile |
| -------------------------------------------- | ------- | ----------------------- |
| Fresh cache                                  | 30.8 ms | 30.1 to 31.6 ms         |
| No cache option (for comparison)             | 39.0 ms | 38.3 to 39.8 ms         |
| Cache missing                                | 65.8 ms | 65.1 to 67.6 ms         |
| Cache stale (the jar changed after training) | 67.7 ms | 66.6 to 68.5 ms         |

> [!NOTE]
> A missing or stale cache is slower than no cache option at all. Run `./build.sh` again after
> you update the status line or upgrade the JDK.

Each case is one render of the sample input through `run.sh`, run 40 times and interleaved with
the other cases, on battery power with Temurin 25.0.5.1.
