# syntax=docker/dockerfile:1.7
#
# Commit image for apache-commons-codec (Java / Jazzer). Built on the org base; adds a JDK + Maven and
# Jazzer (the libFuzzer-based JVM fuzzer) under /opt/toolchains, with every Maven artifact the build and
# the tests need cached in /opt/toolchains/java/m2 so mayhem/build.sh re-runs offline.
FROM ghcr.io/savantenvs/base:20261023

ARG COMMIT
ARG REPO_URL
ARG SOURCE_DATE_EPOCH
ARG SANITIZER_FLAGS
ARG COVERAGE_FLAGS=
ARG MAYHEM_JOBS=

USER root
RUN [ -n "$SOURCE_DATE_EPOCH" ] && repro-sources-list.sh || true ; \
    apt-get update && apt-get install -yq --no-install-recommends openjdk-21-jdk-headless maven ca-certificates \
 && rm -rf /var/lib/apt/lists/*

# The JDK the build and the fuzzers run on, at the fixed toolchain prefix (apt's copy under /usr/lib/jvm stays unused).
RUN mkdir -p /opt/toolchains/java && cp -a /usr/lib/jvm/java-21-openjdk-amd64 /opt/toolchains/java/jdk \
 && chmod -R a+rX /opt/toolchains/java/jdk

# Jazzer 0.30.0 (pinned release + sha256): the `jazzer` launcher and the jar that carries the fuzzing API.
ARG JAZZER_VER=0.30.0
ARG JAZZER_SHA256=6eeaf0026d75599b07527d93b576593ce847cfca8b337a579971a5a9cdf792d0
RUN d=/opt/toolchains/deps/jazzer-${JAZZER_VER} && mkdir -p "$d/bin" "$d/lib" \
 && curl -fsSL -o /tmp/jazzer.tgz \
      https://github.com/CodeIntelligenceTesting/jazzer/releases/download/v${JAZZER_VER}/jazzer-linux-x86-64.tar.gz \
 && echo "${JAZZER_SHA256}  /tmp/jazzer.tgz" | sha256sum -c - \
 && tar -xzf /tmp/jazzer.tgz -C /tmp jazzer jazzer_standalone.jar \
 && mv /tmp/jazzer "$d/bin/jazzer" && mv /tmp/jazzer_standalone.jar "$d/lib/jazzer_standalone.jar" \
 && rm -f /tmp/jazzer.tgz && chmod -R a+rX "$d"

# Maven repository at a fixed, $HOME-independent path, owned by the build identity.
RUN mkdir -p /opt/toolchains/java/m2 && chown -R 2000:2000 /opt/toolchains/java/m2
ENV JAVA_HOME=/opt/toolchains/java/jdk \
    M2_REPO=/opt/toolchains/java/m2 \
    JAZZER_HOME=/opt/toolchains/deps/jazzer-${JAZZER_VER}

USER mayhem
WORKDIR /mayhem
COPY --chown=2000:2000 . /mayhem

RUN bash mayhem/build.sh
RUN if [ -f mayhem/test.sh ]; then bash mayhem/test.sh; else echo "no mayhem/test.sh"; fi

LABEL org.opencontainers.image.source="${REPO_URL}" \
      org.opencontainers.image.revision="${COMMIT}" \
      rlenv.tier="commit" \
      rlenv.source_date_epoch="${SOURCE_DATE_EPOCH}" \
      rlenv.user="mayhem"

USER mayhem
WORKDIR /mayhem
