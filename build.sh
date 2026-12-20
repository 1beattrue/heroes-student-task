#!/usr/bin/env sh
set -eu

cd "$(dirname "$0")"
library=libs/heroes_task_lib-1.0-SNAPSHOT.jar
if [ ! -f "$library" ]; then
    printf '%s\n' "Поместите $library из архива Skillfactory в каталог проекта." >&2
    exit 1
fi

mkdir -p out/classes out/tests dist
javac --release 17 -encoding UTF-8 -Xlint:all -cp "$library"     -d out/classes src/programs/*.java
javac --release 17 -encoding UTF-8 -Xlint:all -cp "$library:out/classes"     -d out/tests test/ProjectTest.java
java -cp "$library:out/classes:out/tests" ProjectTest
jar --create --file dist/heroes-student-task.jar -C out/classes programs
