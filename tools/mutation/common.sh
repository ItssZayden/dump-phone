# Shared by the mutation scripts: where the JDK and JUnit are, and where the work copy lives.
# MUT_WORK: a folder on a disk that allows symbolic links (not exFAT). Default: ~/.dumbphone-mutation.
# JAVA_HOME: the JDK to use, when java and javac are not on the PATH.

# mutator starts bash without Git Bash's own tools on the PATH: find, sed and the like sit beside bash.
PATH="$(dirname "$BASH"):$PATH"

# A path the JDK understands: Git Bash on Windows gives "/c/..." where Java wants "C:/...".
native() {
  if command -v cygpath > /dev/null; then cygpath -m "$1"; else echo "$1"; fi
}

WORK="$(native "${MUT_WORK:-$HOME/.dumbphone-mutation}")"
JAVA_BIN="${JAVA_HOME:+$JAVA_HOME/bin/}"
CACHE="$HOME/.gradle/caches/modules-2/files-2.1"
JUNIT="$(native "$(find "$CACHE/junit/junit/4.13.2" -name 'junit-4.13.2.jar' | head -1)")"
HAMCREST="$(native "$(find "$CACHE/org.hamcrest/hamcrest-core/1.3" -name 'hamcrest-core-1.3.jar' | head -1)")"
case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) SEP=';' ;; *) SEP=':' ;; esac
CP="$JUNIT$SEP$HAMCREST"
