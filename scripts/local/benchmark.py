"""Measure a fresh execution and an incremental change without editing a tracked file."""
from pathlib import Path
import time
from common import gradle, require, BUILD

task = ':app:assembleGithubDebug'
file = Path('app/src/debug/java/fr/synxio/BuildTimingProbe.kt')
require(not file.exists(), f'Fichier déjà présent {file}')
file.parent.mkdir(exist_ok=True, parents=True)


def measure(name, full=False):
    started = time.perf_counter()
    gradle(task, rebuild=full)
    seconds = time.perf_counter() - started
    with (BUILD/'benchmark.csv').open('a') as log:
        log.write(f'{name},{seconds:.3f}\n')
    print(f'{name} {seconds:.3f} s')


try:
    file.write_text('package fr.synxio\ninternal fun buildTimingProbe() = 1\n')
    measure('full', True)
    measure('warmup')
    measure('hot')
    file.write_text('package fr.synxio\ninternal fun buildTimingProbe() = 2\n')
    measure('edit')
finally:
    file.unlink(missing_ok=True)
gradle(task)
