#!/bin/bash
# Runs mutator on files of core, four at a time, in the work copy prep.sh made.
# Usage, from the repository root: tools/mutation/run.sh <package>:<File.java>[,<File.java>...] ...
# Example: tools/mutation/run.sh dict:WordList.java reader:PageCrop.java,PdfPosition.java
# Prints the survivors and each package's total; the full log is $MUT_WORK/last.log.
# MUTATOR: the mutator command, when it is not on the PATH.
. "$(dirname "$0")/common.sh"
HERE="$(native "$(cd "$(dirname "$0")" && pwd)")"
export MUT_WORK="$WORK"
BASH_EXE="$(command -v cygpath > /dev/null && cygpath -w "$BASH" || echo "$BASH")"
export PYTHONUTF8=1
cd "$WORK/dump-phone" || exit 1
: > "$WORK/last.log"
for spec in "$@"; do
  pkg=${spec%%:*}; files=""
  for f in $(echo "${spec#*:}" | tr ',' ' '); do files="$files core/src/main/java/ch/dumbphone/core/$pkg/$f"; done
  rm -rf target/mutation-workers
  echo "### $spec" | tee -a "$WORK/last.log"
  "${MUTATOR:-mutator}" --mutate-all --no-coverage --max-workers 4 \
      --test-command "\"$BASH_EXE\" \"$HERE/fast.sh\" $pkg" $files 2>&1 \
      | tee -a "$WORK/last.log" | grep -aE "SURVIVED|UNCOVERED|^Total|rror"
done
