/* Native entry point for one Jazzer harness. Mayhem wants an ELF target; the fuzzing itself is Jazzer's
 * (libFuzzer-based) engine running the harness class on the JVM. Built once per harness with
 * -DHARNESS=<class> -DJAR=<codec jar> -DDIR=<dir holding jazzer, jazzer_standalone.jar and the harness classes>
 * -DJDK=<JAVA_HOME>. Every command-line argument (corpus dirs, -max_total_time=...) is forwarded to Jazzer. */
#include <stdio.h>
#include <stdlib.h>
#include <unistd.h>

#define STR2(x) #x
#define STR(x) STR2(x)

/* Leak detection is off fleet-wide; the launcher execs straight away and owns nothing worth reporting. */
int __lsan_is_turned_off(void) { return 1; }

int main(int argc, char **argv) {
  char *args[argc + 8];
  int n = 0;
  if (!getenv("JAVA_HOME")) setenv("JAVA_HOME", STR(JDK), 1);
  args[n++] = (char *)STR(DIR) "/jazzer";
  args[n++] = (char *)"--cp=" STR(JAR) ":" STR(DIR) "/classes";
  args[n++] = (char *)"--target_class=" STR(HARNESS);
  args[n++] = (char *)"--agent_path=" STR(DIR) "/jazzer_standalone.jar";
  args[n++] = (char *)"--instrumentation_includes=org.apache.commons.codec.**";
  args[n++] = (char *)"--jvm_args=-Xmx2048m:-Xss1024k";
  for (int i = 1; i < argc; i++) args[n++] = argv[i];
  args[n] = NULL;
  execv(args[0], args);
  perror("execv jazzer");
  return 127;
}
