#!/bin/sh
set -e
mkdir -p out
find src/main/java src/test/java -name '*.java' > out/test-sources.txt
javac -d out @out/test-sources.txt
java -cp out com.ishaangupta.taskapi.TaskApiTests
