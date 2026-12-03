#!/usr/bin/env bash
cd "$(dirname "$0")"
java -cp "out:lib/postgresql-42.7.14.jar" vault.Main "$@"
