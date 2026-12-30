#!/bin/sh
set -e
mkdir -p out
find src/main/java -name '*.java' > out/sources.txt
javac -d out @out/sources.txt
java -cp out com.ishaangupta.taskapi.Main
